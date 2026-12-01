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
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final String[][] groups={
 {"Plavební hlášení","Europoort","Mississippihaven","Dintelhaven","Hartelkanaal","Oude Maas","Dordrecht","Beneden Merwede","Boven Merwede","Nieuwe Merwede","Hollandsch Diep Moerdijkbrug Volkeraksluizen","Waal","Bijlandsch Kanaal","Boven-Rijn Lobith","Rhein Grenze Duisburg Schwelgern"},
 {"Vodní stavy","Duisburg-Ruhrort","Lobith","Nijmegen"},
 {"MGD","Waal Minst Gepeilde Diepte"},
 {"Počasí","Europoort","Maasvlakte","Hoek van Holland","Rotterdam","Rotterdam Airport","Dordrecht","Gorinchem","Nijmegen","Duisburg","Schwelgern"},
 {"Příliv a odliv","Hoek van Holland","Europoort","Dintelhaven","Rotterdam","Oude Maas Spijkenisserbrug","Dordrecht","Gorinchem","Moerdijk"}};
 final String[] terms={"scheepvaartberichten ELWIS vaarweginformatie","waterstand pegel voorspelling","Rijkswaterstaat MGD","weer wind verwachting KNMI DWD","getij hoogwater laagwater voorspelling Rijkswaterstaat"};
 LinearLayout body; Button button; TextView status;
 public void onCreate(Bundle b){super.onCreate(b); ScrollView s=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(24,24,24,24);s.addView(body);button=new Button(this);button.setText("Vyhledat informace");body.addView(button);status=new TextView(this);body.addView(status);setContentView(s);for(int i=0;i<groups.length;i++)for(int j=1;j<groups[i].length;j++)show(groups[i][0]+" — "+groups[i][j],getPreferences(0).getString(i+":"+j,"Data nedostupná"));button.setOnClickListener(v->refresh());}
 void show(String title,String value){TextView t=new TextView(this);t.setText(title+"\n"+value);t.setPadding(0,16,0,16);t.setTextIsSelectable(true);Linkify.addLinks(t,Linkify.WEB_URLS);body.addView(t);}
 void refresh(){button.setEnabled(false);while(body.getChildCount()>2)body.removeViewAt(2);worker.execute(()->{for(int i=0;i<groups.length;i++)for(int j=1;j<groups[i].length;j++){String key=i+":"+j,title=groups[i][0]+" — "+groups[i][j],query=groups[i][j]+" "+terms[i];runOnUiThread(()->status.setText("Vyhledávám: "+title));String result=search(query);if(result.isEmpty())result="Načtení selhalo nebo zdroj nenalezen. Neznamená volnou plavbu.\n"+getPreferences(0).getString(key,"");else getPreferences(0).edit().putString(key,result).apply();final String value=result;runOnUiThread(()->show(title,value));}runOnUiThread(()->{status.setText("Vyhledávání ukončeno. Úplnost není ověřena.");button.setEnabled(true);});});}
 String search(String q){StringBuilder out=new StringBuilder();try{Document d=Jsoup.connect("https://html.duckduckgo.com/html/?q="+URLEncoder.encode(q,"UTF-8")).userAgent("Mozilla/5.0").timeout(15000).get();Set<String> seen=new HashSet<>();for(Element a:d.select("a.result__a")){try{String url=a.absUrl("href");String raw=URI.create(url).getRawQuery();if(raw!=null)for(String part:raw.split("&"))if(part.startsWith("uddg="))url=URLDecoder.decode(part.substring(5),"UTF-8");URI u=URI.create(url);if(!"https".equals(u.getScheme())||!official(u.getHost())||!seen.add(url))continue;Document page=Jsoup.connect(url).timeout(15000).maxBodySize(3000000).get();Element main=page.selectFirst("main, article, [role=main]");if(main==null)main=page.body();main.select("script,style,nav,footer").remove();String value=main.wholeText().trim();if(!value.isEmpty())out.append("Neověřený obsah zdroje — ").append(new Date()).append("\n").append(url).append("\n").append(value).append("\n\n");if(seen.size()>=3)break;}catch(Exception ignored){}}}catch(Exception ignored){}return out.toString();}
 boolean official(String host){if(host==null)return false;for(String d:new String[]{"rws.nl","rijkswaterstaat.nl","vaarweginformatie.nl","portofrotterdam.com","eurisportal.eu","elwis.de","pegelonline.wsv.de","knmi.nl","dwd.de"})if(host.equals(d)||host.endsWith("."+d))return true;return false;}
}
