package cz.apkavoda;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
public class MainActivity extends Activity {
 @Override public void onCreate(Bundle b) { super.onCreate(b); ScrollView s=new ScrollView(this); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(24,24,24,24); s.addView(l); for(String t:new String[]{"Apka voda — vývojová verze", "Plavební hlášení", "Duisburg-Ruhrort / Lobith / Nijmegen", "MGD Waal", "Počasí a vítr", "Příliv a odliv"}) { TextView v=new TextView(this); v.setText(t+"\n"+(t.startsWith("Apka")?"Sběr dat dosud neimplementován":"Data nedostupná")); v.setTextSize(18); v.setPadding(0,16,0,16); l.addView(v); } setContentView(s); }
}
