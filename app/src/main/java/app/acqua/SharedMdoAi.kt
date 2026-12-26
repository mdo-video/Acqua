package app.acqua

import android.content.Context
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import java.security.MessageDigest
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** Shared text inference. Configuration and grants belong exclusively to MDO AI. */
object SharedMdoAi {
    private const val PKG="it.mdovideo.ai"
    private val uri=Uri.parse("content://it.mdovideo.ai.inference")
    enum class State { MISSING, NOT_AUTHORIZED, MODEL_MISSING, READY, UNAVAILABLE }
    data class Status(val state:State=State.UNAVAILABLE,val protocol:Int=0,
        val configured:Boolean=false,val enabled:Boolean=false,val authorized:Boolean=false,val remaining:Int=0){
        val localReady get()=state==State.READY
        val cloudReady get()=protocol>=2&&configured&&enabled&&authorized&&remaining>0
        fun cloudLabel():String=when{
            state==State.MISSING->"Installa MDO AI"
            state==State.NOT_AUTHORIZED->"Autorizza Acqua in MDO AI"
            protocol<2->"Aggiorna o apri MDO AI"
            !configured->"Da configurare in MDO AI"
            !enabled->"Da attivare in MDO AI"
            !authorized->"Autorizza Gemini per Acqua in MDO AI"
            remaining<=0->"Quota giornaliera esaurita"
            else->"Disponibile · $remaining richieste residue"
        }
    }
    private fun trusted(c:Context):Boolean=runCatching {
        val provider=c.packageManager.resolveContentProvider("it.mdovideo.ai.inference",0)?:return false
        if(provider.packageName!=PKG||!provider.exported)return false
        val info=c.packageManager.getPackageInfo(PKG,if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)
        val signatures=if(Build.VERSION.SDK_INT>=28)info.signingInfo?.apkContentsSigners else info.signatures
        val signer=signatures?.singleOrNull()?:return false
        MessageDigest.getInstance("SHA-256").digest(signer.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}=="8dc1b102bb425e2881db6792f0b2b9df32c133b9f1c80fdecd3445507859d1e6"
    }.getOrDefault(false)
    fun status(c:Context):Status{
        if(runCatching{c.packageManager.getPackageInfo(PKG,0)}.isFailure)return Status(State.MISSING)
        if(!trusted(c))return Status()
        return try{
            val r=c.contentResolver.call(uri,"status",null,null)?:return Status()
            Status(if(r.getBoolean("ready"))State.READY else State.MODEL_MISSING,
                r.getInt("protocol",1),r.getBoolean("cloud_configured"),r.getBoolean("cloud_enabled"),
                r.getBoolean("cloud_authorized"),r.getInt("cloud_remaining"))
        }catch(e:SecurityException){Status(State.NOT_AUTHORIZED)}
        catch(e:Exception){Status()}
    }
    fun state(c:Context):State=status(c).state
    fun open(c:Context){
        try {
            if(trusted(c)){
                val intent=Intent().setClassName(PKG,"it.mdovideo.ai.MainActivity")
                if(c is Activity)c.startActivityForResult(intent,853)
                else c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }else{
                val intent=Intent().setClassName("it.mdovideo.store","it.mdovideo.store.MainActivity")
                c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }catch(e:Exception){Toast.makeText(c,"Apri MDO Store e installa MDO AI.",Toast.LENGTH_LONG).show()}
    }
    fun askCloud(c:Context,prompt:String):String {
        val state=status(c)
        check(state.cloudReady){state.cloudLabel()}
        return request(c,"generate_cloud",prompt.take(12000))
    }
    fun ask(c:Context,prompt:String):String=request(c,"generate",prompt.take(4000))
    private fun request(c:Context,method:String,prompt:String):String{
        check(trusted(c)){"Firma di MDO AI non verificata"}
        val result=c.contentResolver.call(uri,method,null,Bundle().apply{putString("prompt",prompt)})?:error("MDO AI non disponibile")
        result.getString("error")?.let{error(it)}
        return result.getString("text")?.takeIf{it.isNotBlank()}?:error("Risposta MDO AI vuota")
    }
}
