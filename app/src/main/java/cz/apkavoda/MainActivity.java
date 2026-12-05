package cz.apkavoda;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.text.util.Linkify;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
public class MainActivity extends Activity {
 final StringBuffer diagnostics=new StringBuffer();
 void failure(String source,Exception e){diagnostics.append(source).append(": ").append(e.getClass().getSimpleName()).append(" — ").append(e.getMessage()).append("\n");android.util.Log.w("ApkaVoda",source,e);}
 String networkProbe(){
 String url="https://www.pegelonline.wsv.de/webservices/rest-api/v2/stations/DUISBURG-RUHRORT/W/currentmeasurement.json";
 try{org.jsoup.Connection.Response response=Jsoup.connect(url).ignoreContentType(true).timeout(12000).execute();org.json.JSONObject m=new org.json.JSONObject(response.body());return "PEGELONLINE HTTP "+response.statusCode()+" — "+m.getString("timestamp")+" — "+m.getDouble("value")+" cm\n"+url;}
 catch(Exception e){failure(url,e);return "Test PEGELONLINE selhal: "+e.getClass().getSimpleName()+" — "+e.getMessage();}
 }
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final String[][] groups={
 {"Plavební hlášení","Europoort","Mississippihaven","Dintelhaven","Hartelkanaal","Oude Maas","Dordrecht","Beneden Merwede","Boven Merwede","Nieuwe Merwede","Hollandsch Diep Moerdijkbrug Volkeraksluizen","Waal","Bijlandsch Kanaal","Boven-Rijn Lobith","Rhein Grenze Duisburg Schwelgern"},
 {"Vodní stavy","Duisburg-Ruhrort","Lobith","Nijmegen"},
 {"MGD","Waal Minst Gepeilde Diepte"},
 {"Počasí","Europoort","Hoek van Holland","Rozenburg"},
 {"Příliv a odliv","Hoek van Holland","Hartelkanaal Hartelbrug","Oude Maas Spijkenisserbrug","Moerdijk"}};
 final String[] terms={"scheepvaartberichten ELWIS vaarweginformatie","waterstand pegel voorspelling","Rijkswaterstaat MGD","weer wind verwachting KNMI DWD","getij hoogwater laagwater voorspelling Rijkswaterstaat"};
 android.webkit.WebView browser;
 LinearLayout body; Button button; TextView status;
 public void onCreate(Bundle b){super.onCreate(b); ScrollView s=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(24,24,24,24);s.addView(body);button=new Button(this);button.setText("Vyhledat informace");body.addView(button);status=new TextView(this);body.addView(status);setContentView(s);for(int j:new int[]{2,3,1})showGauge(groups[1][j],cached("1:"+j));for(int i=2;i<groups.length;i++)for(int j=1;j<groups[i].length;j++)show(groups[i][0]+" — "+groups[i][j],cached(i+":"+j));button.setOnClickListener(v->refresh());}
 String cached(String key){String value=getPreferences(0).getString(key,"");if(value.isEmpty())return "Data nedostupná";long time=getPreferences(0).getLong(key+":time",0);return "Poslední uložený obsah (může být zastaralý), čas uložení: "+(time==0?"neznámý":new Date(time).toString())+"\n"+value;}
 void showGauge(String place,String value){
 String label=place.equals("Duisburg-Ruhrort")?"Duisburg":place;
 String pattern=place.equals("Duisburg-Ruhrort")?"(?m)^\\s*(\\d+(?:[.,]\\d+)?)\\s*cm\\s*$":"Laatste meting:\\s*(\\d+(?:[.,]\\d+)?)\\s*cm";
 java.util.regex.Matcher m=java.util.regex.Pattern.compile(pattern).matcher(value);
 String reading="nedostupné";
 if(m.find()){String number=m.group(1).replaceFirst("[.,]0+$","");reading=number+" cm"+(place.equals("Duisburg-Ruhrort")?"":" NAP");if(value.contains("Poslední uložený obsah"))reading+=" (uloženo)";}
 TextView t=new TextView(this);t.setText(label+" — "+reading);t.setTextSize(20);t.setPadding(0,6,0,6);body.addView(t);
 }
 void show(String title,String value){TextView t=new TextView(this);t.setText(title+"\n"+value);t.setPadding(0,16,0,16);t.setTextIsSelectable(true);Linkify.addLinks(t,Linkify.WEB_URLS);body.addView(t);
 if(value.contains("https://")){Button translate=new Button(this);translate.setText("Přeložit do češtiny");body.addView(translate);TextView translated=new TextView(this);translated.setTextIsSelectable(true);body.addView(translated);translate.setOnClickListener(v->{String lang=title.endsWith("— DE")||title.contains("Duisburg")||title.contains("Schwelgern")||title.contains("Rhein Grenze")?"de":"nl";translateText(value,lang,translated,translate);});}
 }
 void translateText(String original,String lang,TextView target,Button trigger){
 trigger.setEnabled(false);target.setText("Stahuji jazykový model nebo překládám…");
 com.google.mlkit.nl.translate.TranslatorOptions options=new com.google.mlkit.nl.translate.TranslatorOptions.Builder().setSourceLanguage(lang).setTargetLanguage("cs").build();
 com.google.mlkit.nl.translate.Translator translator=com.google.mlkit.nl.translate.Translation.getClient(options);
 translator.downloadModelIfNeeded(new com.google.mlkit.common.model.DownloadConditions.Builder().build()).addOnSuccessListener(unused->{
 worker.execute(()->{
 StringBuilder result=new StringBuilder();
 try{
 for(String line:original.split("\\n",-1)){
 if(line.startsWith("https://")||line.trim().isEmpty()){result.append(line).append("\n");continue;}
 for(int start=0;start<line.length();){
 int end=Math.min(start+1500,line.length());
 if(end<line.length()){int space=line.lastIndexOf(' ',end);if(space>start)end=space+1;}
 result.append(com.google.android.gms.tasks.Tasks.await(translator.translate(line.substring(start,end)),60,TimeUnit.SECONDS));start=end;
 }
 result.append("\n");
 }
 runOnUiThread(()->target.setText("Strojový překlad Google (ML Kit), zdrojový jazyk "+lang+" — ověřte originál.\n"+result));
 }catch(Exception e){runOnUiThread(()->target.setText("Překlad se nezdařil. Originál zůstává zachován."));}
 finally{translator.close();runOnUiThread(()->trigger.setEnabled(true));}
 });
 }).addOnFailureListener(e->{translator.close();target.setText("Jazykový model není dostupný. Originál zůstává zachován.");trigger.setEnabled(true);});
 }

 void refresh(){
 button.setEnabled(false);while(body.getChildCount()>2)body.removeViewAt(2);
 worker.execute(()->{
 try{
 for(int i:new int[]{1,2})for(int j:(i==1?new int[]{2,3,1}:new int[]{1})){
 diagnostics.setLength(0);String key=i+":"+j,title=groups[i][0]+" — "+groups[i][j];
 runOnUiThread(()->status.setText("Načítám: "+title));
 String result;try{result=direct(i,groups[i][j]);}catch(Exception e){failure(title,e);result="";}
 if(result.isEmpty())result="Údaje nedostupné.\n"+diagnostics.toString()+ (getPreferences(0).contains(key)?"\n"+cached(key):"");
 else if(result.contains("https://")&&!result.startsWith("Neověřený obsah zdroje")&&diagnostics.length()==0)getPreferences(0).edit().putString(key,result).putLong(key+":time",System.currentTimeMillis()).apply();
 else if(getPreferences(0).contains(key)&&!result.startsWith("Neověřený obsah zdroje"))result+="\nDílčí chyba načtení; předchozí uložený obsah zachován.\n"+cached(key);
 if(result.startsWith("Neověřený obsah zdroje")&&getPreferences(0).contains(key))result+="\n"+cached(key);
 if(!diagnostics.toString().isEmpty()&&!result.contains(diagnostics.toString()))result+="\nChyby dílčích zdrojů:\n"+diagnostics;
 final String value=result;final int section=i;final String place=groups[i][j];runOnUiThread(()->{if(section==1)showGauge(place,value);else show(title,value);});
 }
 for(int i:new int[]{4,3})for(int j=1;j<groups[i].length;j++){
 diagnostics.setLength(0);String key=i+":"+j,title=groups[i][0]+" — "+groups[i][j];
 runOnUiThread(()->status.setText("Načítám: "+title));
 String result;try{result=direct(i,groups[i][j]);}catch(Exception e){failure(title,e);result="";}
 if(result.isEmpty())result="Údaje nedostupné.\n"+diagnostics.toString()+ (getPreferences(0).contains(key)?"\n"+cached(key):"");
 else if(result.contains("https://")&&!result.startsWith("Neověřený obsah zdroje")&&diagnostics.length()==0)getPreferences(0).edit().putString(key,result).putLong(key+":time",System.currentTimeMillis()).apply();
 else if(getPreferences(0).contains(key)&&!result.startsWith("Neověřený obsah zdroje"))result+="\nDílčí chyba načtení; předchozí uložený obsah zachován.\n"+cached(key);
 if(result.startsWith("Neověřený obsah zdroje")&&getPreferences(0).contains(key))result+="\n"+cached(key);
 if(!diagnostics.toString().isEmpty()&&!result.contains(diagnostics.toString()))result+="\nChyby dílčích zdrojů:\n"+diagnostics;
 final String value=result;runOnUiThread(()->show(title,value));
 }
 }finally{runOnUiThread(()->{status.setText("Aktualizace: "+new Date()+". Úplnost neověřena.");button.setEnabled(true);});}
 });
 }

 String elwisNotices(){
 String url="https://www.elwis.de/DE/dynamisch/Nfb/NfbSearch";
 Set<String> links=new LinkedHashSet<>();
 try{
 Document d=Jsoup.connect(url).timeout(15000).get();
 for(Element a:d.select("a[href]"))if(a.absUrl("href").contains("NfbDetailview"))links.add(a.absUrl("href"));
 }catch(Exception e){failure("ELWIS registry",e);}
 try{
 // ELWIS detail pages can also be found via the public search index.
 Document search=Jsoup.connect("https://html.duckduckgo.com/html/?q="+URLEncoder.encode("site:elwis.de/DE/dynamisch/Nfb/NfbDetailview Rhein Duisburg Schwelgern Wesel Emmerich Lobith","UTF-8")).userAgent("Mozilla/5.0").timeout(15000).get();
 for(Element a:search.select("a.result__a")){try{String link=a.absUrl("href");String query=URI.create(link).getRawQuery();if(query!=null)for(String part:query.split("&"))if(part.startsWith("uddg="))link=URLDecoder.decode(part.substring(5),"UTF-8");URI u=URI.create(link);if("https".equals(u.getScheme())&&("www.elwis.de".equals(u.getHost())||"elwis.de".equals(u.getHost()))&&u.getPath().contains("NfbDetailview"))links.add(link);}catch(Exception ignored){}}
 }catch(Exception e){failure("ELWIS index",e);}
 diagnostics.append("ELWIS: úplnost registru a stránkování nebyly ověřeny; výsledky vyhledávače nejsou úplný registr.\n");
 StringBuilder out=new StringBuilder();Set<String> ids=new HashSet<>();
 for(String link:links)try{
 Document d=Jsoup.connect(link).timeout(15000).get();
 String value=d.body().wholeText();
 if(value.contains("Diese NfB ist abgelaufen")||!value.contains("Einzelansicht der Nachricht")||!value.contains("Wasserstraße Rhein:"))continue;
 boolean match=false;
 for(Element row:d.select("tr")){
 org.jsoup.select.Elements cells=row.select("td");
 if(cells.size()<3)continue;
 java.util.regex.Matcher a=java.util.regex.Pattern.compile("^\\s*(\\d{3},\\d+)").matcher(cells.get(1).wholeText());
 java.util.regex.Matcher b=java.util.regex.Pattern.compile("^\\s*(\\d{3},\\d+)").matcher(cells.get(2).wholeText());
 if(a.find()&&b.find()){double from=Double.parseDouble(a.group(1).replace(',','.')),to=Double.parseDouble(b.group(1).replace(',','.'));if(Math.max(from,to)>=775&&Math.min(from,to)<=865)match=true;}
 }
 if(!match){
 boolean hasRiverKilometres=false;
 for(Element row:d.select("tr")){org.jsoup.select.Elements cells=row.select("td");if(cells.size()>=3&&cells.get(1).wholeText().trim().matches("\\d{3},\\d+.*")&&cells.get(2).wholeText().trim().matches("\\d{3},\\d+.*")){hasRiverKilometres=true;break;}}
 if(hasRiverKilometres)continue;
 String lower=value.toLowerCase(Locale.ROOT);
 for(String location:new String[]{"duisburg","schwelgern","ruhrort","wesel","emmerich","rees","voerde","dinslaken","lobith","spijk","bislich","xanten","orsoy"})if(lower.contains(location)){match=true;break;}
 }
 if(!match)continue;
 java.util.regex.Matcher id=java.util.regex.Pattern.compile("Einzelansicht der Nachricht\\s+(\\d{4}/\\d+)").matcher(value);
 if(id.find()&&!ids.add(id.group(1)))continue;
 out.append(link).append("\n").append(value).append("\n\n");
 }catch(Exception e){failure("ELWIS detail",e);}
 return out.toString();
 }

 boolean matchesRoute(String value){for(int j=1;j<groups[0].length-1;j++)if(matchesWaterway(value,groups[0][j]))return true;return false;}
 boolean matchesWaterway(String value,String place){String lower=value.toLowerCase(Locale.ROOT);String[] aliases=place.equals("Hollandsch Diep Moerdijkbrug Volkeraksluizen")?new String[]{"Hollandsch Diep","Moerdijkbrug","Volkeraksluizen"}:place.equals("Boven-Rijn Lobith")?new String[]{"Boven-Rijn","Bovenrijn","Lobith"}:new String[]{place};for(String alias:aliases)if(lower.contains(alias.toLowerCase(Locale.ROOT)))return true;return false;}
 String renderedNotices(String place){
 CompletableFuture<String> done=new CompletableFuture<>();
 runOnUiThread(()->{
 if(browser!=null)browser.destroy();
 browser=new android.webkit.WebView(this);
 browser.getSettings().setJavaScriptEnabled(true);
 browser.getSettings().setDomStorageEnabled(true);
 browser.getSettings().setAllowFileAccess(false);
 browser.getSettings().setAllowContentAccess(false);
 browser.setWebViewClient(new android.webkit.WebViewClient(){
 boolean started=false;
 @Override public void onPageFinished(android.webkit.WebView view,String url){
 if(started)return;started=true;
 poll(view,done,place,0,new LinkedHashSet<String>());
 }
 });
 browser.loadUrl("https://www.vaarweginformatie.nl/frp/home");
 });
 try{
 String links=done.get(300,TimeUnit.SECONDS);
 StringBuilder out=new StringBuilder();
 for(String url:links.split("\\n")){
 if(!url.startsWith("https://www.vaarweginformatie.nl/frp/nts/FTM/"))continue;
 try{
 Document d=Jsoup.connect(url).timeout(15000).get();
 String value=d.body().wholeText().trim();
 if(!value.contains("Geldig van")||!value.contains("Vaarwegen"))value=renderNoticeDetail(url);
 if(!value.contains("Geldig van")||!value.contains("Vaarwegen")){diagnostics.append("NL: detail hlášení nebyl úplně načten: ").append(url).append("\n");continue;}
 if(place==null?matchesRoute(value):matchesWaterway(value,place))
 out.append(url).append("\n").append(value).append("\n\n");
 }catch(Exception e){failure("Notice detail",e);}
 }
 return out.length()==0?"":"Neověřená úplnost seznamu — "+new Date()+"\n"+out;
 }catch(Exception e){failure("WebView source timeout",e);return "";}
 finally{done.complete("");runOnUiThread(()->{if(browser!=null){browser.destroy();browser=null;}});}
 }

 String renderNoticeDetail(String url){
 CompletableFuture<String> result=new CompletableFuture<>();
 runOnUiThread(()->{
 android.webkit.WebView detail=new android.webkit.WebView(this);
 detail.getSettings().setJavaScriptEnabled(true);
 detail.getSettings().setDomStorageEnabled(true);
 detail.getSettings().setAllowFileAccess(false);
 detail.getSettings().setAllowContentAccess(false);
 detail.setWebViewClient(new android.webkit.WebViewClient(){
 boolean started=false;
 @Override public void onPageFinished(android.webkit.WebView v,String u){if(!started){started=true;pollNoticeDetail(v,result,0);}}
 });
 result.whenComplete((v,e)->runOnUiThread(()->detail.destroy()));
 detail.loadUrl(url);
 });
 try{return result.get(35,TimeUnit.SECONDS);}catch(Exception e){failure("Rendered notice "+url,e);return "";}finally{result.complete("");}
 }
 void pollNoticeDetail(android.webkit.WebView view,CompletableFuture<String> result,int attempt){
 if(result.isDone())return;
 view.evaluateJavascript("document.body ? document.body.innerText : ''",raw->{
 if(result.isDone())return;
 try{String value=String.valueOf(new org.json.JSONTokener(raw).nextValue());if(value.contains("Geldig van")&&value.contains("Vaarwegen")){result.complete(value);return;}}catch(Exception e){failure("Notice DOM",e);}
 if(attempt>=12){diagnostics.append("NL: vypršel limit načítání detailu.\n");result.complete("");return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollNoticeDetail(view,result,attempt+1),2000);
 });
 }

 void poll(android.webkit.WebView view,CompletableFuture<String> done,String place,int attempt,Set<String> collected){
 if(done.isDone()||view!=browser)return;
 String script="(function(){let a=Array.from(document.querySelectorAll('a[href]'));if(!a.some(x=>x.href.includes('/nts/FTM/'))&&!window.__noticeClicked){let b=Array.from(document.querySelectorAll('a,button,[role=button]')).find(x=>x.innerText.trim()==='Alle berichten');if(b){window.__noticeClicked=true;b.click();}}return JSON.stringify({links:a.filter(x=>x.href.includes('/nts/')).map(x=>({url:x.href,text:x.innerText})),text:document.body?document.body.innerText:''});})()";
 view.evaluateJavascript(script,raw->{
 if(done.isDone())return;
 try{
 Object decoded=new org.json.JSONTokener(raw).nextValue();
 org.json.JSONObject data=new org.json.JSONObject(String.valueOf(decoded));
 org.json.JSONArray links=data.getJSONArray("links");
 StringBuilder matches=new StringBuilder();
 for(int k=0;k<links.length();k++){
 org.json.JSONObject link=links.getJSONObject(k);
 String url=link.getString("url"), label=link.getString("text");
 if(!"www.vaarweginformatie.nl".equals(URI.create(url).getHost()))continue;
 if(url.contains("/nts/FTM/"))matches.append(url).append("\n");
 }
 int before=collected.size();for(String link:matches.toString().split("\\n"))if(!link.isEmpty())collected.add(link);
 if(matches.length()>0&&before==collected.size()){if(attempt>=100){diagnostics.append("NL: stránkování se zastavilo bez nových odkazů; úplnost nepotvrzena.\n");done.complete(String.join("\n",collected));return;}new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->poll(view,done,place,attempt+1,collected),2500);return;}
 if(matches.length()>0){view.evaluateJavascript("(function(){let b=Array.from(document.querySelectorAll(\'a,button,[role=button]\')).find(x=>!x.disabled&&x.getAttribute(\'aria-disabled\')!==\'true\'&&/^(volgende|next|volgende pagina)$/i.test((x.getAttribute(\'aria-label\')||x.innerText||\'\').trim()));if(b){b.click();return true;}return false;})()",next->{if(!"true".equals(next)||attempt>=100){if(!"true".equals(next))diagnostics.append("NL: další stránka nebyla rozpoznána; konec registru není ověřen.\n");if(attempt>=100)diagnostics.append("NL: dosažen limit stránkování; seznam může být neúplný.\n");done.complete(String.join("\n",collected));return;}new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->poll(view,done,place,attempt+1,collected),2500);});return;}
 }catch(Exception e){failure("WebView",e);}
 if(attempt>=100){diagnostics.append("NL: vypršel limit čekání na seznam hlášení; úplnost nepotvrzena.\n");done.complete(String.join("\n",collected));return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->poll(view,done,place,attempt+1,collected),2500);
 });
 }
 String search(String q){StringBuilder out=new StringBuilder();try{Document d=Jsoup.connect("https://html.duckduckgo.com/html/?q="+URLEncoder.encode(q,"UTF-8")).userAgent("Mozilla/5.0").timeout(15000).get();Set<String> seen=new HashSet<>();for(Element a:d.select("a.result__a")){try{String url=a.absUrl("href");String raw=URI.create(url).getRawQuery();if(raw!=null)for(String part:raw.split("&"))if(part.startsWith("uddg="))url=URLDecoder.decode(part.substring(5),"UTF-8");URI u=URI.create(url);if(!"https".equals(u.getScheme())||!official(u.getHost())||!seen.add(url))continue;Document page=Jsoup.connect(url).timeout(15000).maxBodySize(3000000).get();Element main=page.selectFirst("main, article, [role=main]");if(main==null)main=page.body();main.select("script,style,nav,footer").remove();String value=main.wholeText().trim();if(!value.isEmpty())out.append("Neověřený obsah zdroje — ").append(new Date()).append("\n").append(url).append("\n").append(value).append("\n\n");if(seen.size()>=3)break;}catch(Exception ignored){failure("Vyhledávání",ignored);}}}catch(Exception ignored){}if(out.length()==0){try{Document d=Jsoup.connect("https://www.google.com/search?q="+URLEncoder.encode(q,"UTF-8")).userAgent("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36").timeout(15000).get();Set<String> seen=new HashSet<>();for(Element a:d.select("a[href]")){try{String url=a.absUrl("href");if(url.contains("/url?")){String raw=URI.create(url).getRawQuery();if(raw!=null)for(String part:raw.split("&"))if(part.startsWith("q=")||part.startsWith("url=")){url=URLDecoder.decode(part.substring(part.indexOf("=")+1),"UTF-8");break;}}URI u=URI.create(url);if(!"https".equals(u.getScheme())||!official(u.getHost())||!seen.add(url))continue;Document page=Jsoup.connect(url).userAgent("Mozilla/5.0").timeout(15000).get();Element main=page.selectFirst("main, article, [role=main]");if(main==null)main=page.body();main.select("script,style,nav,footer").remove();String value=main.wholeText().trim();if(!value.isEmpty())out.append("Neověřený obsah zdroje — ").append(new Date()).append("\n").append(url).append("\n").append(value).append("\n\n");if(seen.size()>=3)break;}catch(Exception ignored){}}}catch(Exception ignored){}}return out.toString();}
 String tide(String place){
 String station=place.equals("Oude Maas Spijkenisserbrug")?"Goidschalxoord":place;
 String stationLabel=station.equals(place)?"":"Náhradní vodočet na Oude Maas: "+station+" (nikoli přímo Spijkenisserbrug).\n";
 String url="https://waterberichtgeving.rws.nl/dynamisch/hwlwtabel/rijnmaasmonding_long.html";
 try{
 Document d=Jsoup.connect(url).timeout(15000).get();StringBuilder header=new StringBuilder(),rows=new StringBuilder();boolean selected=false,seen=false;
 for(Element row:d.select("tr")){
 String line=row.select("td,th").eachText().stream().collect(java.util.stream.Collectors.joining(" | "));
 String normalized=line.replace('\u00a0',' ').trim();
 if(normalized.startsWith("Locatie:")){seen=true;selected=normalized.split("\\|",2)[0].substring(8).trim().equalsIgnoreCase(station);if(selected)rows.append(line).append('\n');continue;}
 if(!seen&&(normalized.contains("Uitgifte")||normalized.contains("Verwachting")||normalized.contains("lokale tijd")||normalized.contains("astronomisch")))header.append(line).append('\n');
 if(selected&&normalized.matches("^\\d{2}-\\d{2}-\\d{4}.*"))rows.append(line).append('\n');
 }
 if(rows.toString().matches("(?s).*\\d{2}-\\d{2}-\\d{4}.*"))return url+"\n"+stationLabel+"Načteno: "+new Date()+"\n"+header+"datum | tijd | verwachte waterstand | astronomisch getij | afwijking\n"+rows+"\nTabulka obsahuje pouze zveřejněnou předpověď; dřívější extrémy dne mohou chybět. Časy HW/LW nejsou obratem proudu.";
 }catch(Exception e){failure("Tide",e);}return "";
 }
 String germanGauge(){
 String url="https://www.pegelonline.wsv.de/webservices/rest-api/v2/stations/DUISBURG-RUHRORT.json?includeCurrentMeasurement=true&includeTimeseries=true";
 try{
 String raw=Jsoup.connect(url).ignoreContentType(true).timeout(15000).execute().body();
 org.json.JSONObject station=new org.json.JSONObject(raw);
 org.json.JSONObject m=station.optJSONObject("currentMeasurement");
 if(m==null){org.json.JSONArray ts=station.optJSONArray("timeseries");if(ts!=null)for(int k=0;k<ts.length();k++){org.json.JSONObject t=ts.getJSONObject(k);if("W".equals(t.optString("shortname")))m=t.optJSONObject("currentMeasurement");}}
 if(m==null)return "";
 org.json.JSONArray series=station.optJSONArray("timeseries");
 if(series!=null){for(int k=0;k<series.length();k++){org.json.JSONObject ts=series.getJSONObject(k);if("W".equals(ts.optString("shortname"))&&! "cm".equalsIgnoreCase(ts.optString("unit")))return "";}}
 return url+"\n"+station.getString("longname")+"\n"+m.getString("timestamp")+"\n"+m.getDouble("value")+" cm\n"+m.toString(2)+"\nPředpověď a změna za 24 h: neověřeno.";
 }catch(Exception e){failure("Gauge",e);return "";}
 }
 String elwisGauge(String place,boolean forecast){
 String station=place.equals("Nijmegen")?"NIJMEGEN%20HAVEN":place.toUpperCase(Locale.ROOT);
 String url="https://www.elwis.de/DE/dynamisch/Wasserstaende/"+(forecast?"Pegelvorhersage:":"Pegeleinzeln:")+station;
 try{Document d=Jsoup.connect(url).timeout(15000).get();StringBuilder out=new StringBuilder();
 for(Element table:d.select("table")){String value=table.text();if(!value.contains("Pegel "+station.replace("%20"," "))||!value.contains("Uhr")||!value.matches("(?s).*\\d{2}:\\d{2}:\\d{2}.*"))continue;
 for(Element row:table.select("tr")){String line=String.join(" | ",row.select("td,th").eachText());if(!line.replace("|","").trim().isEmpty())out.append(line).append("\n");}break;}
 if(out.length()==0)return "";String bodyText=d.body().wholeText();for(String line:bodyText.split("\\n"))if(line.contains("Vorhersagen und Abschätzungen vom")||line.contains("alle Pegel-Angaben"))out.append(line.trim()).append("\n");
 return url+"\n"+(forecast?"Zveřejněná tabulka předpovědi":"Zveřejněná tabulka měření a změn")+" — cm; "+(place.equals("Duisburg-Ruhrort")?"místní pegel":"referenční rovinu NAP ověřte u RWS")+"\n"+out;
 }catch(Exception e){failure("ELWIS gauge",e);return "";}
 }
 String rwsGauge(String place){
 String url="https://waterinfo.rws.nl/embed/publiek/waterhoogte/"+(place.equals("Nijmegen")?"nijmegen.waal":"lobith.bovenrijn.tolkamer")+"/details?weergave=fanchart&view=map";
 CompletableFuture<String> done=new CompletableFuture<>();
 runOnUiThread(()->{
 if(browser!=null)browser.destroy();
 browser=new android.webkit.WebView(this);
 browser.getSettings().setJavaScriptEnabled(true);
 browser.getSettings().setDomStorageEnabled(true);
 browser.getSettings().setAllowFileAccess(false);
 browser.getSettings().setAllowContentAccess(false);
 browser.setWebViewClient(new android.webkit.WebViewClient(){
 boolean started=false;
 @Override public void onPageFinished(android.webkit.WebView view,String u){if(!started){started=true;pollRwsGauge(view,done,place,0);}}
 });
 browser.loadUrl(url);
 });
 try{String value=done.get(65,TimeUnit.SECONDS);return value.isEmpty()?"":url+"\n"+value+"\nRWS: vodní výška v cm NAP. Číselná předpověď 24/48/72 h zatím neověřena.";}
 catch(Exception e){failure(url,e);return "";}
 finally{done.complete("");runOnUiThread(()->{if(browser!=null){browser.destroy();browser=null;}});}
 }
 void pollRwsGauge(android.webkit.WebView view,CompletableFuture<String> done,String place,int attempt){
 if(done.isDone()||view!=browser)return;
 view.evaluateJavascript("document.body ? document.body.innerText : ''",raw->{
 if(done.isDone())return;
 try{String value=String.valueOf(new org.json.JSONTokener(raw).nextValue());
 if(value.contains(place)&&value.contains("Laatste meting")&&value.matches("(?s).*\\d+\\s*cm.*")&&value.matches("(?s).*\\d{2}-\\d{2}-\\d{4}.*")){done.complete(value);return;}
 }catch(Exception e){failure("RWS "+place,e);}
 if(attempt>=24){done.complete("");return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollRwsGauge(view,done,place,attempt+1),2000);
 });
 }


 String rijnpegelMgd(){
 String url="https://rijnpegel.nl/mgd/";
 CompletableFuture<String> done=new CompletableFuture<>();
 runOnUiThread(()->{
 if(browser!=null)browser.destroy();
 browser=new android.webkit.WebView(this);
 browser.getSettings().setJavaScriptEnabled(true);
 browser.getSettings().setDomStorageEnabled(true);
 browser.getSettings().setAllowFileAccess(false);
 browser.getSettings().setAllowContentAccess(false);
 browser.setWebViewClient(new android.webkit.WebViewClient(){
 boolean started=false;
 @Override public void onPageFinished(android.webkit.WebView view,String u){if(!started){started=true;pollMgd(view,done,0);}}
 });
 browser.loadUrl(url);
 });
 try{String value=done.get(55,TimeUnit.SECONDS);return value.isEmpty()?"":url+"\nDoplňkový neoficiální zdroj — pouze zobrazená MGD, nikoli výpočet ponoru.\n"+value;}
 catch(Exception e){failure(url,e);return "";}
 finally{done.complete("");runOnUiThread(()->{if(browser!=null){browser.destroy();browser=null;}});}
 }
 void pollMgd(android.webkit.WebView view,CompletableFuture<String> done,int attempt){
 if(done.isDone()||view!=browser)return;
 String script="(function(){let a=Array.from(document.querySelectorAll('body *')).filter(e=>e.children.length===0&&e.innerText&&e.innerText.includes('Waal')&&e.innerText.includes('actuele MGD'));for(let e of a){let p=e;for(let i=0;i<4&&p;i++,p=p.parentElement){let t=p.innerText||'';if(t.length<1800&&/\\d{2,4}\\s*cm/i.test(t)&&!/aflaaddiepte/i.test(t))return t;}}return '';})()";
 view.evaluateJavascript(script,raw->{
 if(done.isDone())return;
 try{String value=String.valueOf(new org.json.JSONTokener(raw).nextValue());if(value.matches("(?s).*\\d{2,4}\\s*cm.*")){done.complete(value);return;}}
 catch(Exception e){failure("Rijnpegel MGD",e);}
 if(attempt>=22){done.complete("");return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollMgd(view,done,attempt+1),2000);
 });
 }

 String mgd(){
 StringBuilder out=new StringBuilder();
 for(int sub=1;sub<=12;sub++){
 String page="720-"+sub;
 String url="https://teletekst-data.nos.nl/json/"+page;
 try{
 String raw=Jsoup.connect(url).ignoreContentType(true).timeout(12000).execute().body();
 org.json.JSONObject json=new org.json.JSONObject(raw);
 Document doc=Jsoup.parse(json.optString("content",""));
 String value=doc.body().wholeText().trim();
 String lower=value.toLowerCase(Locale.ROOT);
 if(lower.contains("waal")&&(lower.contains("diepte")||lower.contains("mgd"))&&value.matches("(?s).*\\d{2,3}.*")){
 out.append(url).append("\n").append(value).append("\n\n");
 }
 }catch(Exception e){failure("NOS MGD "+page,e);}
 }
 if(out.length()==0)try{
 String url="https://nos.nl/teletekst/720";
 Document d=Jsoup.connect(url).timeout(12000).get();
 for(Element pre:d.select("pre")){String v=pre.wholeText();String l=v.toLowerCase(Locale.ROOT);if(l.contains("waal")&&(l.contains("diepte")||l.contains("mgd"))&&v.matches("(?s).*\\d{2,3}.*"))out.append(url).append("\n").append(v).append("\n");}
 }catch(Exception e){failure("NOS HTML MGD",e);}
 String backup="https://maaslandnautischedienstverlening.nl/mgd-informatieservice/";
 try{
 Document doc=Jsoup.connect(backup).timeout(12000).get();
 for(Element table:doc.select("table")){
 String value=table.wholeText();String lower=value.toLowerCase(Locale.ROOT);
 if(lower.contains("waal")&&value.matches("(?s).*\\d{2,3}.*")){
 out.append(backup).append("\n");for(Element row:table.select("tr"))out.append(String.join(" | ",row.select("td,th").eachText())).append("\n");out.append("\n");
 }
 }
 }catch(Exception e){failure("MGD HTML",e);}
 String rendered=rijnpegelMgd();if(!rendered.isEmpty())out.append(rendered).append("\n\n");
 if(out.length()==0)return "";
 return "Neověřená úplnost a aktuálnost MGD — "+new Date()+"\n"+out+"MGD není garantovaná hloubka. Chybějící úseky a předpovědi nejsou dopočítávány. Ověřte datum publikace a originál.";
 }

 String weather(String place){
 String coords=place.equals("Europoort")?"lat=51.95&lon=4.12":place.equals("Hoek van Holland")?"lat=51.98&lon=4.13":"lat=51.90&lon=4.25";
 String url="https://api.met.no/weatherapi/locationforecast/2.0/complete?"+coords;
 try{
 String raw=Jsoup.connect(url).userAgent("ApkaVoda/1.0 (https://github.com/ketivnosek-lgtm/Apka-voda)").ignoreContentType(true).timeout(15000).execute().body();
 org.json.JSONArray ts=new org.json.JSONObject(raw).getJSONObject("properties").getJSONArray("timeseries");
 java.time.ZoneId zone=java.time.ZoneId.of("Europe/Amsterdam");
 java.time.LocalDate today=java.time.LocalDate.now(zone);
 StringBuilder out=new StringBuilder("MET Norway — modelová předpověď, nikoli měření\n");
 String[] dirs={"S","SV","V","JV","J","JZ","Z","SZ"};
 double[] limits={0.3,1.6,3.4,5.5,8,10.8,13.9,17.2,20.8,24.5,28.5,32.7};
 int count=0;
 for(int k=0;k<ts.length();k++){
 org.json.JSONObject t=ts.getJSONObject(k),data=t.getJSONObject("data"),d=data.getJSONObject("instant").getJSONObject("details");
 java.time.ZonedDateTime time=java.time.Instant.parse(t.getString("time")).atZone(zone);
 if(time.toLocalDate().isBefore(today)||time.toLocalDate().isAfter(today.plusDays(1)))continue;
 if(count>0&&time.getHour()%6!=0)continue;
 if(!d.has("wind_speed")||!d.has("air_temperature"))continue;
 double wind=d.getDouble("wind_speed");int bft=0;while(bft<limits.length&&wind>=limits[bft])bft++;
 String dir=d.has("wind_from_direction")?dirs[((int)Math.round(d.getDouble("wind_from_direction")/45.0))%8]:"?";
 out.append(time.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM. HH:mm"))).append(" | ").append(dir).append(" ").append(bft).append(" Bft / ").append(Math.round(wind*3.6)).append(" km/h | ").append(d.getDouble("air_temperature")).append(" °C");
 if(d.has("wind_speed_of_gust"))out.append(" | nárazy ").append(Math.round(d.getDouble("wind_speed_of_gust")*3.6)).append(" km/h");
 org.json.JSONObject next=data.optJSONObject("next_6_hours");if(next!=null){org.json.JSONObject details=next.optJSONObject("details");if(details!=null&&details.has("precipitation_amount"))out.append(" | srážky za 6 h ").append(details.getDouble("precipitation_amount")).append(" mm");}
 if(d.has("fog_area_fraction"))out.append(" | pokrytí mlhou ").append(d.getDouble("fog_area_fraction")).append(" %");
 out.append("\n");count++;
 }
 if(count==0)return "";
 return out+"Dohlednost a výstrahy: tento zdroj neověřuje.\n"+url;
 }catch(Exception e){failure("MET Norway",e);return "";}
 }
 String direct(int group,String place){ 
 if(group==1){String gauge=place.equals("Duisburg-Ruhrort")?germanGauge():rwsGauge(place);String history=elwisGauge(place,false);String forecast=elwisGauge(place,true);if((!gauge.isEmpty()&&!gauge.startsWith("Test PEGELONLINE selhal"))||!history.isEmpty()||!forecast.isEmpty())return "Neověřená úplnost vodních stavů — "+new Date()+"\n"+gauge+"\n"+history+"\n"+forecast+"\nChybějící údaje a předpovědi nejsou ověřeny; bez vlastních výpočtů."; }
 if(group==2)return mgd();
 if(group==3)return weather(place);
 
 if(group==4)return tide(place);
 String[] urls;
 if(group==0)urls=new String[]{"https://www.vaarweginformatie.nl/","https://www.elwis.de/DE/dynamisch/Nfb/","https://pin.portofrotterdam.com/"};
 else if(group==1)urls=place.equals("Duisburg-Ruhrort")?new String[]{"https://www.pegelonline.wsv.de/gast/stammdaten?pegelnr=2770010"}:new String[]{"https://waterberichtgeving.rws.nl/"};
 else if(group==2)urls=new String[]{"https://www.vaarweginformatie.nl/"};
 else if(group==3)urls=new String[]{"https://www.knmi.nl/nederland-nu/maritiem/marifoon"};
 else urls=new String[]{"https://waterberichtgeving.rws.nl/dynamisch/hwlwtabel/rijnmaasmonding_long.html"};
 StringBuilder out=new StringBuilder();
 for(String url:urls){try{
 Document doc=Jsoup.connect(url).userAgent("Mozilla/5.0").timeout(12000).get();
 Element main=doc.selectFirst("main, article, [role=main]");if(main==null)main=doc.body();
 main.select("script,style,nav,footer").remove();
 String value=main.wholeText().trim();
 if(value.toLowerCase(Locale.ROOT).contains(place.toLowerCase(Locale.ROOT)) && value.matches("(?s).*\\d.*")){
 out.append("Neověřený obsah zdroje; úplnost a aktuálnost údajů nepotvrzena — ").append(new Date()).append("\n").append(url).append("\n").append(value).append("\n\n");
 }
 }catch(Exception e){failure("Zdroj "+url,e);}}
 return out.toString();
 }
 boolean official(String host){if(host==null)return false;for(String d:new String[]{"rws.nl","rijkswaterstaat.nl","vaarweginformatie.nl","portofrotterdam.com","eurisportal.eu","elwis.de","pegelonline.wsv.de","knmi.nl","dwd.de","nos.nl","maaslandnautischedienstverlening.nl","rijnpegel.nl"})if(host.equals(d)||host.endsWith("."+d))return true;return false;}
}
