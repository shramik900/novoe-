package ru.znanie.next;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class BotFarmerActivity extends Activity {
    private static final int BG=Color.rgb(246,248,253), TEXT=Color.rgb(35,49,75), MUTED=Color.rgb(111,126,150);
    private static final int BLUE=Color.rgb(69,105,225), CYAN=Color.rgb(38,163,159);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView wallet, level, claimSummary;
    private final TextView[] timers=new TextView[3];
    private final ProgressBar[] bars=new ProgressBar[3];
    private final Button[] assignmentButtons=new Button[3];
    private final int[] nodeColors={Color.rgb(220,154,53),Color.rgb(55,166,118),Color.rgb(77,139,220)};
    private final String[] nodeNames={"Шахта","Ферма","Лаборатория"};
    private final String[] nodeIcons={"⛏","🌱","⚗"};
    private final String[] nodeDetails={"Добыча монет для общего баланса","Опыт для уровня игрока","Значки для коллекции достижений"};
    private final Runnable ticker=new Runnable(){@Override public void run(){updateTimers();handler.postDelayed(this,1000L);}};

    @Override protected void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(Color.WHITE);render();}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(ticker);handler.post(ticker);}
    @Override protected void onPause(){handler.removeCallbacks(ticker);super.onPause();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private GradientDrawable gradient(int a,int b,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(radius));return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private void gap(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private LinearLayout card(LinearLayout parent){LinearLayout c=col();c.setPadding(dp(16),dp(15),dp(16),dp(15));c.setBackground(shape(Color.WHITE,21,Color.rgb(228,234,245)));c.setElevation(dp(4));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);parent.addView(c,p);return c;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setTextColor(Color.WHITE);b.setBackground(gradient(Color.rgb(74,123,238),Color.rgb(86,83,205),15));b.setElevation(dp(3));return b;}
    private SharedPreferences prefs(){return getSharedPreferences("znayka_profile",MODE_PRIVATE);}
    private void render(){
        LinearLayout shell=col();shell.setBackgroundColor(BG);shell.setPadding(dp(16),dp(12),dp(16),dp(10));
        LinearLayout header=row();TextView back=text("‹",32,BLUE,true);back.setGravity(Gravity.CENTER);header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(46)));back.setOnClickListener(v->finish());
        TextView title=text("БОТ-ФАРМЕР",18,TEXT,true);title.setPadding(dp(8),0,0,0);header.addView(title,new LinearLayout.LayoutParams(0,dp(46),1));
        header.addView(text("● OFFLINE",10,CYAN,true));shell.addView(header);
        ScrollView scroll=new ScrollView(this);LinearLayout content=col();content.setPadding(0,dp(8),0,dp(24));scroll.addView(content);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout hero=card(content);hero.setBackground(gradient(Color.rgb(42,112,197),Color.rgb(92,81,197),24));hero.setElevation(dp(7));
        hero.addView(text("🤖  ТВОЙ ДОБЫТЧИК",11,Color.rgb(221,238,255),true));gap(hero,7);
        hero.addView(text("Отправь бота добывать ресурсы",21,Color.WHITE,true));gap(hero,6);
        hero.addView(text("Он продолжает работу, пока приложение закрыто. Забирай награду при возвращении.",12,Color.rgb(232,240,255),false));gap(hero,14);
        wallet=text("",14,Color.WHITE,true);hero.addView(wallet);level=text("",12,Color.rgb(230,239,255),true);hero.addView(level);
        claimSummary=text("",12,Color.rgb(230,239,255),false);hero.addView(claimSummary);gap(hero,10);
        Button collect=button("Забрать добычу  ✓");collect.setTextColor(Color.WHITE);hero.addView(collect);
        collect.setOnClickListener(v->{BotFarmerEconomy.State earned=BotFarmerEconomy.collect(this,System.currentTimeMillis());Toast.makeText(this,earned.coins+ " монет • "+earned.xp+" XP • "+earned.badges+" значков",Toast.LENGTH_LONG).show();render();});
        LinearLayout map=card(content);map.addView(text("КАРТА ТОЧЕК ДОБЫЧИ",11,BLUE,true));gap(map,4);
        map.addView(text("Каждая активная точка занимает один слот бота.",12,MUTED,false));gap(map,10);
        for(int i=0;i<3;i++)buildNode(map,i);
        LinearLayout upgrades=card(content);upgrades.addView(text("УЛУЧШЕНИЯ БОТА",11,BLUE,true));gap(upgrades,6);
        int balance=prefs().getInt("points",0);int speed=prefs().getInt("bot_farmer_speed",0);int cap=prefs().getInt("bot_farmer_cap_hours",8);int slots=prefs().getInt("bot_farmer_slots",1);
        upgrades.addView(text("Монеты для улучшений: "+balance,13,TEXT,true));gap(upgrades,9);
        addUpgrade(upgrades,"⚡ Скорость добычи","Сейчас: +"+(speed*20)+"% • следующий уровень +20%",BotFarmerEconomy.speedUpgradeCost(speed),speed>=5,()->BotFarmerEconomy.buySpeed(this));
        addUpgrade(upgrades,"⏱ Размер капы","Сейчас: "+cap+" ч • максимум 24 ч",BotFarmerEconomy.capUpgradeCost(cap),cap>=24,()->BotFarmerEconomy.buyCap(this));
        addUpgrade(upgrades,"🤖 Слоты бота","Сейчас: "+slots+"/3 • второй и третий слоты открывают новые точки",BotFarmerEconomy.slotUpgradeCost(slots),slots>=3,()->BotFarmerEconomy.buySlot(this));
        LinearLayout rules=card(content);rules.addView(text("ПРАВИЛА ОФЛАЙН-ДОБЫЧИ",13,TEXT,true));gap(rules,6);
        rules.addView(text("• Старт: 1 слот и 8 часов накопления.\n• Скорость растёт на 20% за улучшение.\n• Капа увеличивается на 2 часа за улучшение, максимум 24 часа.\n• Если приложение закрыто дольше капы, лишнее время не начисляется.\n• Данные и таймер хранятся на устройстве.",12,MUTED,false));
        setContentView(shell);updateTimers();
    }
    private void buildNode(LinearLayout parent,int node){
        LinearLayout c=col();c.setPadding(dp(12),dp(12),dp(12),dp(12));c.setBackground(shape(Color.rgb(248,250,255),17,Color.rgb(231,236,247)));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);parent.addView(c,cp);
        LinearLayout top=row();TextView icon=text(nodeIcons[node],27,nodeColors[node],true);icon.setGravity(Gravity.CENTER);top.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(46)));
        LinearLayout labels=col();labels.addView(text(nodeNames[node],16,TEXT,true));labels.addView(text(nodeDetails[node],11,MUTED,false));top.addView(labels,new LinearLayout.LayoutParams(0,-2,1));c.addView(top);
        timers[node]=text("",11,nodeColors[node],true);c.addView(timers[node]);bars[node]=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bars[node].setMax(1000);bars[node].setProgressTintList(android.content.res.ColorStateList.valueOf(nodeColors[node]));c.addView(bars[node],new LinearLayout.LayoutParams(-1,dp(8)));
        Button assign=button("Назначить бота");assign.setTextColor(Color.WHITE);assignmentButtons[node]=assign;c.addView(assign);
        assign.setOnClickListener(v->{BotFarmerEconomy.collect(this,System.currentTimeMillis());boolean changed=BotFarmerEconomy.toggleNode(this,node);if(!changed)Toast.makeText(this,"Нет свободного слота. Купи дополнительный слот или освободи текущий.",Toast.LENGTH_LONG).show();render();});
    }
    private void addUpgrade(LinearLayout parent,String name,String detail,int cost,boolean maxed,java.util.concurrent.Callable<Boolean> purchase){
        LinearLayout line=row();LinearLayout info=col();info.addView(text(name,14,TEXT,true));info.addView(text(detail,11,MUTED,false));line.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button buy=button(maxed?"Максимум":"Улучшить • "+cost+" монет");buy.setEnabled(!maxed);if(maxed)buy.setAlpha(.55f);line.addView(buy,new LinearLayout.LayoutParams(dp(144),dp(48)));
        parent.addView(line);gap(parent,8);
        buy.setOnClickListener(v->{try{if(!purchase.call())Toast.makeText(this,"Недостаточно монет.",Toast.LENGTH_SHORT).show();else Toast.makeText(this,"Улучшение куплено!",Toast.LENGTH_SHORT).show();render();}catch(Exception ignored){}});
    }
    private void updateTimers(){
        BotFarmerEconomy.State s=BotFarmerEconomy.state(this,System.currentTimeMillis());
        int coins=prefs().getInt("points",0),xp=prefs().getInt("experience",0),badges=prefs().getInt("bot_farmer_badges",0);
        if(wallet!=null)wallet.setText("Баланс: "+coins+" монет  •  XP: "+xp+"  •  Значки: "+badges);
        if(level!=null)level.setText("Уровень "+(1+xp/500)+"  •  "+(xp%500)+"/500 XP до следующего уровня  •  Слоты: "+s.slots+"/3");
        if(claimSummary!=null)claimSummary.setText("Бот накопил: "+s.coins+" монет, "+s.xp+" XP, "+s.badges+" значков");
        for(int i=0;i<3;i++)if(timers[i]!=null&&bars[i]!=null){
            boolean active=s.active(i);
            long remaining=active?s.remainingMs:s.capMs;
            int progress=active?(int)(s.elapsedMs*1000L/Math.max(1L,s.capMs)):0;
            bars[i].setProgress(progress);
            timers[i].setText((active?"● Бот работает":"○ Свободная точка")+"  •  "+(active?"до капы: "+format(remaining):"назначь бота для запуска"));
            assignmentButtons[i].setText(active?"Снять бота":"Назначить бота");
        }
    }
    private String format(long ms){long sec=Math.max(0,ms/1000);long h=sec/3600,m=(sec%3600)/60;return h+" ч "+m+" мин";}
}
