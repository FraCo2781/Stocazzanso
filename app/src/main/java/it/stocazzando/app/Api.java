package it.stocazzando.app;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

final class Api {
    static final String ORIGIN="https://sto-cazzando.forgivinggown1.chatgpt.site";
    static JSONObject object(Object... pairs) {
        try {
            JSONObject j=new JSONObject();
            for(int i=0;i<pairs.length;i+=2) j.put(String.valueOf(pairs[i]),pairs[i+1]);
            return j;
        }catch(Exception e){throw new IllegalArgumentException(e);}
    }
    static JSONObject request(String action,String token,JSONObject params)throws Exception{
        JSONObject body=new JSONObject(params.toString());
        body.put("action",action);body.put("version",2);
        if(token!=null&&!token.isEmpty())body.put("token",token);
        HttpURLConnection c=(HttpURLConnection)new URL(ORIGIN+"/api/group").openConnection();
        c.setRequestMethod("POST");c.setDoOutput(true);c.setConnectTimeout(12000);c.setReadTimeout(18000);
        c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("Accept","application/json");
        c.setInstanceFollowRedirects(false);
        try{
            byte[] data=body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(data.length);
            try(java.io.OutputStream out=c.getOutputStream()){out.write(data);}
            int code=c.getResponseCode();
            InputStream raw=code>=200&&code<300?c.getInputStream():c.getErrorStream();
            if(raw==null)throw new Exception("Server non raggiungibile ("+code+")");
            String text;
            try(InputStream in=raw;ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
                text=out.toString("UTF-8");
            }
            JSONObject j;
            try{j=new JSONObject(text);}catch(Exception e){throw new Exception("Risposta del server non valida ("+code+")");}
            if(code<200||code>=300)throw new Exception(j.optString("error","Errore "+code));
            return j;
        }finally{c.disconnect();}
    }
}
