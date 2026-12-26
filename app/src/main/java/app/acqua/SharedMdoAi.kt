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

/** Text-only local inference; MDO AI owns the single shared model and user grants. */
object SharedMdoAi {
    private const val PKG="it.mdovideo.ai"
    private val uri=Uri.parse("content://it.mdovideo.ai.inference")
    enum class State { MISSING, NOT_AUTHORIZED, MODEL_MISSING, READY, UNAVAILABLE }
    private fun trusted(c:Context):Boolean=runCatching {
        val provider=c.packageManager.resolveContentProvider("it.mdovideo.ai.inference",0)?:return false
        if(provider.packageName!=PKG||!provider.exported)return false
        val info=c.packageManager.getPackageInfo(PKG,if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)
        val signatures=if(Build.VERSION.SDK_INT>=28)info.signingInfo?.apkContentsSigners else info.signatures
        val signer=signatures?.singleOrNull()?:return false
        MessageDigest.getInstance("SHA-256").digest(signer.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)}=="8dc1b102bb425e2881db6792f0b2b9df32c133b9f1c80fdecd3445507859d1e6"
    }.getOrDefault(false)
    fun state(c:Context):State{
        if(runCatching{c.packageManager.getPackageInfo(PKG,0)}.isFailure)return State.MISSING
        if(!trusted(c))return State.UNAVAILABLE
        return try{
            val result=c.contentResolver.call(uri,"status",null,null)
            if(result==null)State.UNAVAILABLE else if(result.getBoolean("ready"))State.READY else State.MODEL_MISSING
        }catch(e:SecurityException){State.NOT_AUTHORIZED}
        catch(e:Exception){State.UNAVAILABLE}
    }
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
    fun ask(c:Context,prompt:String):String{
        check(trusted(c)){"Firma di MDO AI non verificata"}
        val result=c.contentResolver.call(uri,"generate",null,Bundle().apply{putString("prompt",prompt.take(4000))})?:error("MDO AI non disponibile")
        result.getString("error")?.let{error(it)}
        return result.getString("text")?.takeIf{it.isNotBlank()}?:error("Risposta MDO AI vuota")
    }
}
