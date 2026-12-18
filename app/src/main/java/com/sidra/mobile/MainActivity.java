package com.sidra.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.net.Uri;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private WebView ui;
    private final ExecutorService queue = Executors.newSingleThreadExecutor();
    private final String origin = "https://appassets.androidplatform.net/";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff08191e);
        getWindow().setNavigationBarColor(0xff08191e);
        ui = new WebView(this);
        ui.setBackgroundColor(0xff08191e);
        ui.getSettings().setAllowFileAccess(false);
        ui.getSettings().setAllowContentAccess(false);
        // Only the bundled resources explicitly served below are accessible to WebView.
        ui.getSettings().setJavaScriptEnabled(true);
        ui.getSettings().setDomStorageEnabled(true);
        ui.setWebChromeClient(new WebChromeClient());
        ui.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r){
                String url=r.getUrl().toString();
                if(url.startsWith(origin)){
                    String name=url.substring(origin.length());
                    String type=name.equals("index.html")?"text/html":(name.equals("control.js")||name.equals("app_ui.js")||name.equals("icons.js"))?"application/javascript":name.equals("ui.css")?"text/css":name.equals("scene.jpg")?"image/jpeg":name.equals("logo.png")?"image/png":
                        (name.equals("SidraPro-Regular.ttf")||name.equals("SidraPro-Bold.ttf")||name.equals("SidraPro-SemiBold.ttf"))?"font/ttf":null;
                    if(type!=null) try{return new WebResourceResponse(type,"UTF-8",getAssets().open(name));}
                    catch(IOException ignored){}
                }
                return new WebResourceResponse("text/plain","UTF-8",null);
            }
        });
        ui.addJavascriptInterface(new Phone(),"Phone");
        setContentView(ui);
        ui.loadUrl(origin+"index.html");
    }
    private Discovery discovery;
    private TvInstall job;
    private static boolean valid(String ip){
        if(!ip.matches("(10|192\\.168|172\\.(1[6-9]|2[0-9]|3[01]))(\\.(0|[1-9][0-9]{0,2})){2,3}")||ip.split("\\.").length!=4)return false;
        for(String p:ip.split("\\."))if(Integer.parseInt(p)>255)return false;
        return true;
    }
    private void stopDiscovery(){if(discovery!=null){discovery.stop();discovery=null;}}
    private void discover(){
        stopDiscovery();
        Discovery[] ref=new Discovery[1];
        discovery=ref[0]=new Discovery(getSystemService(android.net.nsd.NsdManager.class),(ip,name)->runOnUiThread(()->{
            if(discovery==ref[0]&&valid(ip)&&!isDestroyed())
                ui.evaluateJavascript("found("+JSONObject.quote(ip)+","+JSONObject.quote(name)+")",null);
        }));
        discovery.start();
        ui.postDelayed(()->{if(discovery==ref[0])stopDiscovery();},18000);
    }
    private void cancel(){
        if(job!=null){job.close();job=null;}
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private void begin(String ip){
        if(isDestroyed()||job!=null)return;
        if(!valid(ip)){ui.evaluateJavascript("failed()",null);return;}
        stopDiscovery();
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TvInstall[] ref=new TvInstall[1];
        job=ref[0]=new TvInstall((phase,pct)->runOnUiThread(()->{
            if(job==ref[0])ui.evaluateJavascript("progress("+phase+","+pct+")",null);
        }));
        queue.execute(()->{
            boolean success=false;
            try(TvInstall tv=ref[0];android.content.res.AssetFileDescriptor file=getAssets().openFd("tv.bin");
                    InputStream stream=file.createInputStream()){
                tv.install(ip,stream,file.getLength());
                success=true;
            }catch(Exception failure){android.util.Log.w("SidraInstall","Install failed",failure);}
            boolean done=success;
            runOnUiThread(()->{
                if(job!=ref[0])return;
                cancel();
                if(done)getPreferences(0).edit().putString("tv",ip).apply();
                if(!done)ui.evaluateJavascript("failed()",null);
            });
        });
    }
    public final class Phone {
        @JavascriptInterface public void discoverTV(){runOnUiThread(()->{if(!isDestroyed())discover();});}
        @JavascriptInterface public void stopTV(){runOnUiThread(()->{stopDiscovery();cancel();});}
        @JavascriptInterface public void installTV(String ip){runOnUiThread(()->begin(ip));}

        @JavascriptInterface public void setThemeColor(String hex){
            if(hex!=null&&hex.matches("#[0-9a-fA-F]{6}")){
                int col=android.graphics.Color.parseColor(hex);
                runOnUiThread(()->{
                    if(!isDestroyed()){
                        getWindow().setStatusBarColor(col);
                        getWindow().setNavigationBarColor(col);
                        ui.setBackgroundColor(col);
                    }
                });
            }
        }
        @JavascriptInterface public String saved(){return getPreferences(0).getString("tv","");}
        @JavascriptInterface public void guide(){
            runOnUiThread(()->{
                try{startActivity(new android.content.Intent("android.intent.action.VIEW",Uri.parse("https://diagoo1.github.io/Sidra-TV/#install")));}
                catch(android.content.ActivityNotFoundException ignored){}
            });
        }
        @JavascriptInterface public void request(int id,String ip,String op,String arg){
            queue.execute(()->{
                String result;
                try{result=call(ip,op,arg).toString();}
                catch(Exception e){result="{\"offline\":true}";}
                String script="reply("+id+","+result+")";
                runOnUiThread(()->{if(!isDestroyed())ui.evaluateJavascript(script,null);});
            });
        }
    }
    private JSONObject call(String ip,String op,String arg)throws Exception{
        if(!valid(ip))throw new IOException();
        String path;
        boolean design=op.equals("design"),layout=design||op.equals("layout");
        boolean ctrl=op.startsWith("control:");
        boolean list=ctrl||op.equals("apps")||op.equals("stations")||op.equals("addons")||op.equals("prayer")||op.equals("device")||op.equals("mushaf");
        boolean postText=op.equals("send")||op.equals("message")||op.equals("photo")||op.equals("restore");
        boolean save=((layout||ctrl)&&!arg.isEmpty())||postText;
        byte[] postBody=null;
        if(save&&!op.equals("photo")&&!op.equals("restore")&&arg.getBytes("UTF-8").length>32768)throw new IOException();
        if(op.equals("pair")&&arg.matches("[0-9]{4}"))path="pair?code="+arg;
        else {
            String token=getPreferences(0).getString("auth."+ip,"");
            if(op.equals("sound")&&arg.isEmpty())path="sound?read=1";
            else if(design)path="design?mobile=1";
            else if(layout)path="layout?mobile=1";
            else if(ctrl)path="control?domain="+Uri.encode(op.substring(8));
            else if(op.equals("apps"))path="apps?mobile=1";
            else if(op.equals("addons"))path="addons?mobile=1";
            else if(op.equals("addon_toggle")&&!arg.isEmpty())path="addon?id="+Uri.encode(arg);
            else if(op.equals("addon_open")&&!arg.isEmpty())path="addon?open=1&id="+Uri.encode(arg);
            else if(op.equals("mushaf"))path=arg.isEmpty()?"mushaf?read=1":"mushaf?"+arg;
            else if(op.equals("prayer"))path=arg.isEmpty()?"prayer?read=1":"prayer?"+arg;
            else if(op.equals("device"))path=arg.isEmpty()?"device?read=1":"device?"+arg;
            else if(op.equals("stations"))path="stations?mobile=1";
            else if(op.equals("launch")&&!arg.isEmpty())path="launch?pkg="+Uri.encode(arg);
            else if(op.equals("radio")&&arg.matches("[0-9]+"))path="radio?i="+arg;
            else if(op.equals("stop"))path="stop?mobile=1";
            else if(op.equals("send")&&!arg.isEmpty()){path="send?mobile=1";postBody=arg.getBytes("UTF-8");}
            else if(op.equals("photo")&&!arg.isEmpty()){path="photo?mobile=1";postBody=android.util.Base64.decode(arg,android.util.Base64.DEFAULT);}
            else if(op.equals("restore")&&!arg.isEmpty()){path="restore?mobile=1";postBody=android.util.Base64.decode(arg,android.util.Base64.DEFAULT);}
            else if(op.equals("backup"))path="admin?probe=1";
            else if(op.equals("message")&&!arg.isEmpty()){
                JSONObject mj=new JSONObject(arg);
                path="message?d="+mj.optInt("d",0)+"&n="+Uri.encode(mj.optString("n",""));
                postBody=mj.optString("m","").getBytes("UTF-8");
            }
            else if(op.equals("key")&&arg.equals("none"))path="admin?probe=1";
            else if(op.equals("key")&&arg.matches("left|right|up|down|ok|back|home|menu"))path="key?k="+arg;
            else if(op.equals("vol")&&arg.matches("up|down|mute"))path="vol?d="+arg;
            else throw new IOException();
            path+="&t="+Uri.encode(token);
        }
        HttpURLConnection c=(HttpURLConnection)new URL("http://"+ip+":8765/api/"+path).openConnection(Proxy.NO_PROXY);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(3500);
        c.setReadTimeout(3500);
        c.setUseCaches(false);
        try{
        if(save){
            byte[] body=postBody!=null?postBody:arg.getBytes("UTF-8");
            c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(body.length);
            c.setRequestProperty("Content-Type",postBody!=null?"text/plain; charset=utf-8":"application/json");
            try(OutputStream out=c.getOutputStream()){out.write(body);}
        }
        try(InputStream in=c.getInputStream()){
            byte[] bytes=new byte[(layout||list)?262144:4096];
            int n=0,r;
            while(n<bytes.length&&(r=in.read(bytes,n,bytes.length-n))>0)n+=r;
            JSONObject j=new JSONObject(new String(bytes,0,n,"UTF-8"));
            if(design||list||postText)return j;
            if(layout)return new JSONObject().put("ok",j.optBoolean("ok")).put("auth",j.optBoolean("auth"))
                .put("locked",j.optBoolean("locked")).put("items",j.optJSONArray("items"));
            boolean ok=j.optBoolean("ok") || (op.equals("key") && arg.equals("none") && j.optBoolean("admin"));
            if(ok&&op.equals("pair")){
                String token=j.getString("token");
                if(token.isEmpty())throw new IOException();
                getPreferences(0).edit().putString("auth."+ip,token).putString("tv",ip).apply();
            }
            return new JSONObject().put("ok",ok).put("auth",j.optBoolean("auth")).put("wait",j.optBoolean("wait"))
                .put("unavailable",j.optBoolean("unavailable")).put("fixed",j.optBoolean("fixed"))
                .put("level",j.optInt("level",-1)).put("muted",j.optBoolean("muted"));
        }
        }finally{c.disconnect();}
    }
    @Override public void onBackPressed(){ui.evaluateJavascript("back()",v->{if(!"true".equals(v))finish();});}
    @Override protected void onDestroy(){stopDiscovery();cancel();queue.shutdownNow();ui.destroy();super.onDestroy();}
}




