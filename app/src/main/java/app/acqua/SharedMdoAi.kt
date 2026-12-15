package app.acqua

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** Text-only local inference; MDO AI owns the single shared model and user grants. */
object SharedMdoAi {
    private const val PKG="it.mdovideo.ai"
    private val uri=Uri.parse("content://it.mdovideo.ai.inference")
    enum class State { MISSING, NOT_AUTHORIZED, MODEL_MISSING, READY, UNAVAILABLE }
    fun state(c:Context):State{
        if(runCatching{c.packageManager.getPackageInfo(PKG,0)}.isFailure)return State.MISSING
        return try{
            val result=c.contentResolver.call(uri,"status",null,null)
            if(result==null)State.UNAVAILABLE else if(result.getBoolean("ready"))State.READY else State.MODEL_MISSING
        }catch(e:SecurityException){State.NOT_AUTHORIZED}
        catch(e:Exception){State.UNAVAILABLE}
    }
    fun open(c:Context){
        val launch=c.packageManager.getLaunchIntentForPackage(PKG)
        val intent=launch?:Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/mdo-video/MDO-App-Store/releases/latest"))
        c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun ask(c:Context,prompt:String):String{
        val result=c.contentResolver.call(uri,"generate",null,Bundle().apply{putString("prompt",prompt.take(4000))})?:error("MDO AI non disponibile")
        result.getString("error")?.let{error(it)}
        return result.getString("text")?.takeIf{it.isNotBlank()}?:error("Risposta MDO AI vuota")
    }
}
