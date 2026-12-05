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
 {"Počasí","Duisburg","Europoort","Hoek van Holland","Rozenburg"},
 {"Příliv a odliv","Hoek van Holland","Hartelkanaal Hartelbrug","Oude Maas Spijkenisserbrug","Moerdijk"}};
 final String[] terms={"scheepvaartberichten ELWIS vaarweginformatie","waterstand pegel voorspelling","Rijkswaterstaat MGD","weer wind verwachting KNMI DWD","getij hoogwater laagwater voorspelling Rijkswaterstaat"};
 android.webkit.WebView browser;
 LinearLayout body; Button button; TextView status;
 final String[] pages={"Duisburg","Lobith","Nijmegen","Europoort","Hoek van Holland","Rozenburg","Hartelbrug","Spijkenisse","Moerdijk","Hartelmond","Harmsenbrug","Zdroje"};
 final Map<String,LinearLayout> panels=new LinkedHashMap<>();
 String activePage="Duisburg";
 void selectPage(String name){activePage=name;for(String p:pages)panels.get(p).setVisibility(p.equals(name)?android.view.View.VISIBLE:android.view.View.GONE);}
 LinearLayout panel(String title){for(String p:pages)if(!p.equals("Zdroje")&&title.contains(p))return panels.get(p);return panels.get("Zdroje");}
 public void onCreate(Bundle b){super.onCreate(b);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff000000);root.setPadding(16,Math.round(48*getResources().getDisplayMetrics().density),16,16);
 button=new Button(this);button.setText("Vyhledat informace");root.addView(button);status=new TextView(this);status.setTextColor(0xffffffff);root.addView(status);
 HorizontalScrollView tabs=new HorizontalScrollView(this);LinearLayout bar=new LinearLayout(this);tabs.addView(bar);root.addView(tabs);
 ScrollView s=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);s.addView(body);root.addView(s,new LinearLayout.LayoutParams(-1,0,1));
 for(String p:pages){Button tab=new Button(this);tab.setText(p);bar.addView(tab);tab.setOnClickListener(v->selectPage(p));LinearLayout page=new LinearLayout(this);page.setOrientation(1);panels.put(p,page);body.addView(page);}
 setContentView(root);selectPage(activePage);for(int j:new int[]{2,3,1})showGauge(groups[1][j],cached("1:"+j));for(int i=2;i<groups.length;i++)for(int j=1;j<groups[i].length;j++)show(groups[i][0]+" — "+groups[i][j],cached(i+":"+j));button.setOnClickListener(v->refresh());refresh();}
 String cached(String key){String value=getPreferences(0).getString(key,"");if(value.isEmpty())return "Data nedostupná";long time=getPreferences(0).getLong(key+":time",0);return "Poslední uložený obsah (může být zastaralý), čas uložení: "+(time==0?"neznámý":new Date(time).toString())+"\n"+value;}
 void showGauge(String place,String value){
 String label=place.equals("Duisburg-Ruhrort")?"Duisburg":place;
 String pattern=place.equals("Duisburg-Ruhrort")?"(?m)^\\s*(\\d+(?:[.,]\\d+)?)\\s*cm\\s*$":"Laatste meting:\\s*(\\d+(?:[.,]\\d+)?)\\s*cm";
 java.util.regex.Matcher m=java.util.regex.Pattern.compile(pattern).matcher(value);
 String reading="nedostupné";
 if(m.find()){String number=m.group(1).replaceFirst("[.,]0+$","");reading=number+" cm"+(place.equals("Duisburg-Ruhrort")?"":" NAP");if(value.contains("Poslední uložený obsah"))reading+=" (uloženo)";}
 TextView t=new TextView(this);t.setText(label+" — "+reading);t.setTextSize(20);t.setTextColor(0xff90caf9);t.setBackgroundColor(0xff202020);t.setPadding(12,10,12,10);panel(label).addView(t);
 }
 void show(String title,String value){String clean=value.replaceAll("https?://[^\\s]+","").trim();TextView t=new TextView(this);t.setText(title+"\n"+clean);t.setTextColor(0xffffffff);t.setBackgroundColor(0xff202020);t.setPadding(12,16,12,16);t.setTextIsSelectable(true);if(title.startsWith("MGD")){for(String p:new String[]{"Lobith","Nijmegen"}){TextView m=new TextView(this);m.setText(t.getText());m.setTextColor(0xffffffff);m.setPadding(12,16,12,16);panels.get(p).addView(m);}}else panel(title).addView(t);if(title.contains("proudění")||title.startsWith("Příliv a odliv"))renderMarine(title,value);java.util.regex.Matcher links=java.util.regex.Pattern.compile("https?://[^\\s]+").matcher(value);while(links.find()){TextView link=new TextView(this);link.setText(title+"\n"+links.group());link.setTextColor(0xff90caf9);Linkify.addLinks(link,Linkify.WEB_URLS);panels.get("Zdroje").addView(link);}}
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
 button.setEnabled(false);for(LinearLayout page:panels.values())page.removeAllViews();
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
 loadDuisburgForecast();
 for(String p:new String[]{"Hoek van Holland","Hartelmond","Spijkenisse","Harmsenbrug"}){final String place=p;final String result=portCurrent(p);runOnUiThread(()->show(place+" – proudění",result));}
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


 final String forecastUrl="https://www.elwis.de/DE/dynamisch/Wasserstaende/Pegelvorhersage:DUISBURG-RUHRORT";
 void loadDuisburgForecast(){
 try{
 Document d=Jsoup.connect(forecastUrl).timeout(15000).get();
 String all=d.body().text();
 java.util.regex.Matcher issue=java.util.regex.Pattern.compile("Vorhersagen und Abschätzungen vom:\\s*(\\d{2}\\.\\d{2}\\.\\d{4})\\s*um\\s*(\\d{2}:\\d{2})").matcher(all);
 if(!issue.find())throw new Exception("Datum vydání nenalezeno");
 String issued=issue.group(1)+" "+issue.group(2);
 java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.GERMANY);fmt.setTimeZone(TimeZone.getTimeZone("Europe/Berlin"));fmt.setLenient(false);
 long now=System.currentTimeMillis(),limit=now+48L*3600000;
 TreeMap<Long,Integer> values=new TreeMap<>();Map<Long,String> kinds=new HashMap<>();
 for(Element table:d.select("table")){
 ArrayList<String> dates=new ArrayList<>(),types=new ArrayList<>();
 for(Element row:table.select("tr")){
 org.jsoup.select.Elements cells=row.select("th,td");
 if(cells.isEmpty())continue;
 if(dates.isEmpty()){
 for(Element cell:cells){java.util.regex.Matcher date=java.util.regex.Pattern.compile("\\d{2}\\.\\d{2}\\.\\d{4}").matcher(cell.text());if(date.find()){dates.add(date.group());types.add(cell.text().contains("Abschätzung")?"Odhad":cell.text().contains("Vorhersage")?"Předpověď":"Měření");}}
 continue;}
 int ti=-1;String time="";
 for(int i=0;i<cells.size();i++){String s=cells.get(i).text().trim();if(s.matches("\\d{2}:\\d{2}:\\d{2}")){ti=i;time=s.substring(0,5);break;}}
 if(ti<0)continue;
 int pos=ti+1;
 for(int j=0;j<dates.size()&&pos<cells.size();j++){
 String kind=types.get(j),v=cells.get(pos++).text().trim();
 if(kind.equals("Měření")){if(pos<cells.size()&&cells.get(pos).text().trim().startsWith("("))pos++;continue;}
 if(!v.matches("\\d{1,4}"))continue;
 long stamp=fmt.parse(dates.get(j)+" "+time).getTime();
 if(stamp>=now&&stamp<=limit&&(!values.containsKey(stamp)||kind.equals("Předpověď"))){values.put(stamp,Integer.parseInt(v));kinds.put(stamp,kind);}
 }
 }
 }
 if(values.isEmpty())throw new Exception("Tabulka předpovědi nebyla rozpoznána");
 StringBuilder rows=new StringBuilder("Vydáno: "+issued+" (SEČ/SELČ)\nDatum a čas     cm     Typ\n");
 for(long t:values.keySet())rows.append(fmt.format(new Date(t))).append("   ").append(values.get(t)).append("   ").append(kinds.get(t)).append("\n");
 runOnUiThread(()->{
 show("Duisburg – předpověď ELWIS (48 h)",rows+"\n"+forecastUrl);
 panels.get("Duisburg").addView(new android.view.View(this){
 final android.graphics.Paint p=new android.graphics.Paint(3);
 @Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float left=65,right=getWidth()-20,top=25,bottom=getHeight()-40;int min=Collections.min(values.values()),max=Collections.max(values.values());if(max==min){min--;max++;}p.setColor(0xffaaaaaa);p.setTextSize(24);canvas.drawText(max+" cm",2,top+8,p);canvas.drawText(min+" cm",2,bottom,p);canvas.drawLine(left,top,left,bottom,p);canvas.drawLine(left,bottom,right,bottom,p);canvas.drawText("0 h",left,bottom+30,p);canvas.drawText("48 h",right-55,bottom+30,p);float px=0,py=0;boolean first=true;p.setStrokeWidth(4);for(long t:values.keySet()){float x=left+(right-left)*(t-now)/(48f*3600000),y=bottom-(bottom-top)*(values.get(t)-min)/(float)(max-min);p.setColor(kinds.get(t).equals("Odhad")?0xffffb74d:0xff90caf9);if(!first)canvas.drawLine(px,py,x,y,p);canvas.drawCircle(x,y,5,p);px=x;py=y;first=false;}}
 },new LinearLayout.LayoutParams(-1,Math.round(220*getResources().getDisplayMetrics().density)));
 });
 }catch(Exception e){failure("ELWIS forecast",e);runOnUiThread(()->show("Duisburg – předpověď ELWIS","Údaje nedostupné: "+e.getMessage()+"\n"+forecastUrl));}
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


 void renderMarine(String title,String raw){
 boolean current=title.contains("proudění");LinearLayout target=panel(title);
 TreeMap<Long,Double> points=new TreeMap<>();java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm",Locale.ROOT);fmt.setTimeZone(TimeZone.getTimeZone("Europe/Amsterdam"));fmt.setLenient(false);long now=System.currentTimeMillis();StringBuilder turns=new StringBuilder();StringBuilder speeds=new StringBuilder();
 for(String line:raw.split("\\n"))try{
 java.util.regex.Matcher date=java.util.regex.Pattern.compile("(\\d{2}-\\d{2}-\\d{4})\\s*(?:\\|\\s*)?(\\d{2}:\\d{2})").matcher(line);if(!date.find())continue;long ts=fmt.parse(date.group(1)+" "+date.group(2)).getTime();if(ts<now||ts>now+172800000L)continue;
 if(current){
 String lower=line.toLowerCase(Locale.ROOT);
 if(lower.matches(".*(?:kentering|slack water|stroomkentering).*"))turns.append(fmt.format(new Date(ts))).append("\n");
 java.util.regex.Matcher speed=java.util.regex.Pattern.compile("(-?\\d+(?:[.,]\\d+)?)\\s*(km/h|m/s|knots?|knopen|kt)\\b",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(line);if(!speed.find())continue;
 double v=Double.parseDouble(speed.group(1).replace(',','.'));String unit=speed.group(2).toLowerCase(Locale.ROOT);if(unit.equals("m/s"))v*=3.6;else if(!unit.equals("km/h"))v*=1.852;
 boolean up=lower.matches(".*(?:vloed|flood|upstream|stroomopwaarts).*"),down=lower.matches(".*(?:eb|ebb|downstream|stroomafwaarts).*");if(up==down){speeds.append(fmt.format(new Date(ts))).append(" | ").append(String.format(Locale.GERMANY,"%.2f km/h",Math.abs(v))).append(" | směr neověřen\n");continue;}
 v=up?Math.abs(v):-Math.abs(v);points.put(ts,v);
 TextView arrow=new TextView(this);arrow.setText(fmt.format(new Date(ts))+"  "+(up?"↑":"↓")+"  "+String.format(Locale.GERMANY,"%.2f km/h",Math.abs(v)));arrow.setTextColor(up?0xff66bb6a:0xffffa726);target.addView(arrow);
 }else{String[] a=line.split("\\s*\\|\\s*");if(a.length>=4&&a[2].matches("-?\\d+"))points.put(ts,Double.parseDouble(a[2]));}
 }catch(Exception ignored){}
 if(current){TextView info=new TextView(this);info.setTextColor(0xffffffff);info.setText(speeds+"Publikovaný čas obratu: "+(turns.length()==0?"nedostupný":turns.toString()));target.addView(info);}
 if(points.isEmpty()){TextView missing=new TextView(this);missing.setTextColor(0xffaaaaaa);missing.setText("Graf: ověřené hodnoty nedostupné");target.addView(missing);return;}
 target.addView(new android.view.View(this){final android.graphics.Paint p=new android.graphics.Paint(3);
 @Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float l=75,r=getWidth()-20,t=30,b=getHeight()-45;double min=Collections.min(points.values()),max=Collections.max(points.values());if(current){min=Math.min(min,0);max=Math.max(max,0);}if(min==max){min--;max++;}p.setColor(0xffaaaaaa);p.setTextSize(22);canvas.drawText(String.format(Locale.ROOT,"%.1f",max),2,t,p);canvas.drawText(String.format(Locale.ROOT,"%.1f",min),2,b,p);canvas.drawText(current?"km/h":"cm NAP",l,t-8,p);canvas.drawLine(l,t,l,b,p);canvas.drawLine(l,b,r,b,p);canvas.drawText("0 h",l,b+28,p);canvas.drawText("48 h",r-55,b+28,p);if(current){float z=(float)(b-(b-t)*(0-min)/(max-min));canvas.drawLine(l,z,r,z,p);}boolean first=true;float px=0,py=0;p.setStrokeWidth(3);for(long ts:points.keySet()){double v=points.get(ts);float x=l+(r-l)*(ts-now)/172800000f,y=(float)(b-(b-t)*(v-min)/(max-min));p.setColor(current?(v>=0?0xff66bb6a:0xffffa726):0xff90caf9);if(!first)canvas.drawLine(px,py,x,y,p);canvas.drawCircle(x,y,4,p);first=false;px=x;py=y;}}
 },new LinearLayout.LayoutParams(-1,Math.round(220*getResources().getDisplayMetrics().density)));
 }

 String portCurrent(String place){
 String url="https://weather-tide.portofrotterdam.com/";
 CompletableFuture<String> done=new CompletableFuture<>();
 runOnUiThread(()->{
 android.webkit.WebView w=new android.webkit.WebView(this);
 w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);w.getSettings().setAllowFileAccess(false);w.getSettings().setAllowContentAccess(false);
 w.setWebViewClient(new android.webkit.WebViewClient(){boolean started=false;@Override public void onPageFinished(android.webkit.WebView v,String u){if(!started){started=true;pollPort(v,place,done,0,false);}}});
 done.whenComplete((v,e)->runOnUiThread(()->w.destroy()));w.loadUrl(url);
 });
 try{return done.get(45,TimeUnit.SECONDS)+"\n"+url;}catch(Exception e){failure("Port of Rotterdam "+place,e);return "Proudění nedostupné.\n"+url;}finally{done.complete("");}
 }
 void pollPort(android.webkit.WebView w,String place,CompletableFuture<String> done,int n,boolean selected){
 if(done.isDone())return;if(n>=18){done.complete("Publikované údaje proudění nebyly rozpoznány.");return;}
 String station=org.json.JSONObject.quote(place.equals("Spijkenisse")?"Spijkenissebrug":place);
 String js="(function(){let name="+station+";let nodes=Array.from(document.querySelectorAll('button,a,[role=tab],option'));let el=nodes.find(x=>(x.innerText||x.textContent||'').trim().toLowerCase()===name.toLowerCase());if(!"+selected+"&&el){if(el.tagName==='OPTION'){el.parentElement.value=el.value;el.parentElement.dispatchEvent(new Event('change',{bubbles:true}));}else el.click();return JSON.stringify({selected:true});}let tables=Array.from(document.querySelectorAll('table')).map(t=>({head:t.innerText,rows:Array.from(t.querySelectorAll('tr')).map(r=>Array.from(r.querySelectorAll('th,td')).map(c=>c.innerText.trim()))}));return JSON.stringify({selected:false,tables:tables});})()";
 w.evaluateJavascript(js,raw->{boolean next=selected;try{Object decoded=new org.json.JSONTokener(raw).nextValue();org.json.JSONObject data=new org.json.JSONObject(String.valueOf(decoded));next=selected||data.optBoolean("selected");if(selected){org.json.JSONArray tables=data.optJSONArray("tables");StringBuilder out=new StringBuilder();java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm",Locale.ROOT);fmt.setTimeZone(TimeZone.getTimeZone("Europe/Amsterdam"));fmt.setLenient(false);long now=System.currentTimeMillis();if(tables!=null)for(int i=0;i<tables.length();i++){org.json.JSONObject t=tables.getJSONObject(i);String head=t.optString("head").toLowerCase(Locale.ROOT);if(!(head.contains("stroom")||head.contains("current")||head.contains("kentering")))continue;org.json.JSONArray rows=t.getJSONArray("rows");for(int j=0;j<rows.length();j++){org.json.JSONArray row=rows.getJSONArray(j);String line="";for(int k=0;k<row.length();k++)line+=(k==0?"":" | ")+row.optString(k);java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d{2}-\\d{2}-\\d{4})\\s*(?:\\|\\s*)?(\\d{2}:\\d{2})").matcher(line);if(m.find()){long ts=fmt.parse(m.group(1)+" "+m.group(2)).getTime();if(ts>=now&&ts<=now+172800000L)out.append(line).append("\n");}}}if(out.length()>0){done.complete("Publikované řádky proudění (48 h; původní jednotky a směr):\n"+out);return;}}}catch(Exception e){failure("Port DOM",e);}final boolean s=next;new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollPort(w,place,done,n+1,s),2000);});
 }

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
 if(rows.toString().matches("(?s).*\\d{2}-\\d{2}-\\d{4}.*")){
 StringBuilder compact=new StringBuilder("Čas | HW/LW | předpověď | astronomická hladina (cm NAP)\n");java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm",Locale.ROOT);fmt.setTimeZone(TimeZone.getTimeZone("Europe/Amsterdam"));long now=System.currentTimeMillis();
 TreeMap<Long,int[]> points=new TreeMap<>();
 for(String line:rows.toString().split("\\n")){String[] a=line.split("\\s*\\|\\s*");if(a.length<4||!a[0].matches("\\d{2}-\\d{2}-\\d{4}"))continue;try{long when=fmt.parse(a[0]+" "+a[1]).getTime();points.put(when,new int[]{Integer.parseInt(a[2]),Integer.parseInt(a[3])});}catch(Exception ignored){}}
 for(long when:points.keySet()){if(when<now||when>now+172800000L)continue;int[] v=points.get(when);Long prev=points.lowerKey(when),next=points.higherKey(when);String kind="—";if(prev!=null||next!=null){boolean high=(prev==null||v[1]>points.get(prev)[1])&&(next==null||v[1]>points.get(next)[1]);boolean low=(prev==null||v[1]<points.get(prev)[1])&&(next==null||v[1]<points.get(next)[1]);if(high)kind="HW";else if(low)kind="LW";}compact.append(fmt.format(new Date(when))).append(" | ").append(kind).append(" | ").append(v[0]).append(" | ").append(v[1]).append("\n");}
 if(compact.toString().split("\\n").length<2)compact.setLength(0);
 if(compact.length()>0)return stationLabel+compact+"\nProud a čas obratu: zatím nedostupné.\n"+url;
 }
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



 String maaslandMgd(){try{Document d=Jsoup.connect("https://maaslandnautischedienstverlening.nl/mgd-informatieservice/").timeout(15000).get();StringBuilder s=new StringBuilder();for(Element r:d.select("tr")){String t=r.text();if(t.toLowerCase(Locale.ROOT).contains("spijk")&&t.toLowerCase(Locale.ROOT).contains("woudrichem"))s.append(t).append("\n");}return s.toString();}catch(Exception e){failure("Maasland MGD",e);return "";}}
 String mgdDays(String raw){java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("dd-MM-yyyy",Locale.ROOT);f.setTimeZone(TimeZone.getTimeZone("Europe/Amsterdam"));String today=f.format(new Date()),tomorrow=f.format(new Date(System.currentTimeMillis()+86400000L));StringBuilder a=new StringBuilder(),b=new StringBuilder();for(String l:raw.split("\\n")){if(l.contains(today))a.append(l).append("\n");if(l.contains(tomorrow))b.append(l).append("\n");}return "Dnes:\n"+(a.length()==0?"Nedostupné\n":a)+"Zítra:\n"+(b.length()==0?"Nedostupné\n":b);}
 String weather48(String place){
 double lat=51.95,lon=4.14;if(place.equals("Duisburg")){lat=51.45;lon=6.73;}else if(place.equals("Hoek van Holland")){lat=51.98;lon=4.13;}else if(place.equals("Rozenburg")){lat=51.90;lon=4.25;}
 String url="https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&hourly=temperature_2m,precipitation,weather_code,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m&timezone=Europe%2FAmsterdam&forecast_days=3";
 try{org.json.JSONObject h=new org.json.JSONObject(Jsoup.connect(url).ignoreContentType(true).timeout(15000).execute().body()).getJSONObject("hourly");org.json.JSONArray times=h.getJSONArray("time");java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm",Locale.ROOT);fmt.setTimeZone(TimeZone.getTimeZone("Europe/Amsterdam"));long now=System.currentTimeMillis();StringBuilder out=new StringBuilder("Modelová předpověď na 48 h\n");String[] dirs={"S","SSV","SV","VSV","V","VJV","JV","JJV","J","JJZ","JZ","ZJZ","Z","ZSZ","SZ","SSZ"};double[] thresholds={1,6,12,20,29,39,50,62,75,89,103,118};for(int i=0;i<times.length();i++){String t=times.getString(i);long ts=fmt.parse(t).getTime();if(ts<now||ts>now+172800000L)continue;int hour=Integer.parseInt(t.substring(11,13));if(hour%6!=0&&out.length()>40)continue;double speed=h.getJSONArray("wind_speed_10m").optDouble(i);int b=0;while(b<thresholds.length&&speed>=thresholds[b])b++;double dir=h.getJSONArray("wind_direction_10m").optDouble(i);int wc=h.getJSONArray("weather_code").optInt(i,-1);out.append(t.replace('T',' ')).append(" ").append(hour<6?"Noc":hour<12?"Ráno":hour<18?"Odpoledne":"Večer").append("\n").append(h.getJSONArray("temperature_2m").optString(i)).append(" °C | vítr ").append(Double.isNaN(dir)?"?":dirs[((int)Math.round(dir/22.5))%16]).append(" ").append(Double.isNaN(speed)?"?":b).append(" Bft | nárazy ").append(h.getJSONArray("wind_gusts_10m").optString(i)).append(" km/h\nSrážky ").append(h.getJSONArray("precipitation").optString(i)).append(" mm/h | dohlednost ").append(h.getJSONArray("visibility").optString(i)).append(" m | mlha ").append(wc==45||wc==48?"ano":wc<0?"nedostupné":"neindikována").append("\n\n");}return out+"\n"+url;}catch(Exception e){failure("Open-Meteo",e);return "";}
 }

 String mgd(){
 String url="https://www.vaarweginformatie.nl/frp/hydro/mgd";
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
 try{String value=done.get(60,TimeUnit.SECONDS);return mgdDays(value+"\n"+maaslandMgd())+"\n"+url+"\nhttps://maaslandnautischedienstverlening.nl/mgd-informatieservice/";}
 catch(Exception e){failure("Vaarweginformatie MGD",e);return "";}
 finally{done.complete("");runOnUiThread(()->{if(browser!=null){browser.destroy();browser=null;}});}
 }
 void pollMgd(android.webkit.WebView view,CompletableFuture<String> done,int attempt){
 if(done.isDone()||view!=browser)return;
 String script="(function(){let t=document.body?document.body.innerText:'';let out=[];let re=/Spijk\\s*[-–]\\s*Woudrichem\\s+(\\d{2}-\\d{2}-\\d{4})\\s+(\\d{2}:\\d{2})\\s+(\\d+)\\s*cm/gi;for(let m of t.matchAll(re))out.push('Spijk–Woudrichem | '+m[1]+' '+m[2]+' | '+m[3]+' cm');return [...new Set(out)].join('\\n');})()";
 view.evaluateJavascript(script,raw->{
 if(done.isDone())return;
 try{String v=String.valueOf(new org.json.JSONTokener(raw).nextValue());if(v.contains("Spijk–Woudrichem")&&v.matches("(?s).*\\d+ cm.*")){done.complete(v);return;}}catch(Exception ignored){}
 if(attempt>=25){done.complete("");return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollMgd(view,done,attempt+1),2000);
 });
 }
 String weather(String place){
 String url=place.equals("Europoort")?"https://www.weeronline.nl/Europa/Nederland/Europoort/4057926":place.equals("Hoek van Holland")?"https://www.weeronline.nl/Europa/Nederland/Hoek-van-Holland/4057928":"https://www.weeronline.nl/Europa/Nederland/Rozenburg/4057934";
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
 @Override public void onPageFinished(android.webkit.WebView view,String u){if(!started){started=true;pollWeather(view,done,0);}}
 });
 browser.loadUrl(url);
 });
 try{String value=done.get(40,TimeUnit.SECONDS);return value.isEmpty()?"":"Weeronline — zveřejněná předpověď\n"+value+"\n"+url;}
 catch(Exception e){failure("Weeronline",e);return "";}
 finally{done.complete("");runOnUiThread(()->{if(browser!=null){browser.destroy();browser=null;}});}
 }
 void pollWeather(android.webkit.WebView view,CompletableFuture<String> done,int attempt){
 if(done.isDone()||view!=browser)return;
 String script="(function(){let t=document.body?document.body.innerText:'';let out=[];let today=t.indexOf('Weer vandaag'),next=t.indexOf('5 dagen weersverwachting',today);if(today<0||next<0)return '';let s=t.slice(today,next);let dirs={oost:'V',oostzuidoost:'VJV',oostnoordoost:'VSV',west:'Z',westzuidwest:'ZJZ',zuid:'J',noord:'S',zuidwest:'JZ',zuidoost:'JV',noordwest:'SZ',noordoost:'SV'};function compact(x){let temp=x.match(/-?\\d+°/g)||[],wind=x.match(/Wind vanuit (?:data_wind_direction_long_)?([a-z]+),\\s*(\\d+)\\s*beaufort/i),rain=x.match(/\\d+(?:[,.]\\d+)?\\s*mm/),fog=x.match(/(?:mist|zichtbaarheid|zicht|nevel)[^\\n]*/i);return [temp.join(' / '),wind?'vítr '+(dirs[wind[1]]||wind[1])+' '+wind[2]+' Bft':'',rain?rain[0]:'',fog?fog[0]:''].filter(Boolean).join(' | ');}let re=/(Ochtend|Middag|Avond|Nacht)\\s*([\\s\\S]*?)(?=Ochtend|Middag|Avond|Nacht|Bekijk|$)/g;let names={Ochtend:'Ráno',Middag:'Odpoledne',Avond:'Večer',Nacht:'Noc'};for(let m of s.matchAll(re)){let v=compact(m[2]);if(v)out.push(names[m[1]]+': '+v);}let days=t.slice(next);let matches=[...days.matchAll(/(?:^|\\n)(Ma|Di|Wo|Do|Vr|Za|Zo)\\s*\\n\\s*(\\d{1,2}\\s+[a-z]{3})\\s*\\n([\\s\\S]*?)(?=\\n(?:Ma|Di|Wo|Do|Vr|Za|Zo)\\s*\\n|$)/gi)];if(matches.length>1){let v=compact(matches[1][3]);if(v)out.push('Zítra '+matches[1][2]+': '+v);}return out.length?'Dnes\\n'+out.join('\\n')+'\\nDohlednost a mlha: pokud neuvedeno, údaj nedostupný.':'';})()";
 view.evaluateJavascript(script,raw->{
 if(done.isDone())return;
 try{String v=String.valueOf(new org.json.JSONTokener(raw).nextValue());if(v.startsWith("Dnes")&&v.contains("°")){done.complete(v);return;}}catch(Exception ignored){}
 if(attempt>=15){done.complete("");return;}
 new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pollWeather(view,done,attempt+1),2000);
 });
 }
 String direct(int group,String place){ 
 if(group==1){String gauge=place.equals("Duisburg-Ruhrort")?germanGauge():rwsGauge(place);String history=elwisGauge(place,false);String forecast=elwisGauge(place,true);if((!gauge.isEmpty()&&!gauge.startsWith("Test PEGELONLINE selhal"))||!history.isEmpty()||!forecast.isEmpty())return "Neověřená úplnost vodních stavů — "+new Date()+"\n"+gauge+"\n"+history+"\n"+forecast+"\nChybějící údaje a předpovědi nejsou ověřeny; bez vlastních výpočtů."; }
 if(group==2)return mgd();
 if(group==3){String v=weather48(place);return v.isEmpty()&&!place.equals("Duisburg")?weather(place):v;}
 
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
