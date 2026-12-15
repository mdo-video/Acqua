package app.acqua

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mdovideo.localai.LocalAi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AcquaLocalAiSettings(){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var ready by remember { mutableStateOf(LocalAi.ready(c)) }
    var prefer by remember { mutableStateOf(AcquaLocalAi.preferred(c)) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    val supported=LocalAi.supported(c)
    var sharedState by remember{mutableStateOf(SharedMdoAi.State.UNAVAILABLE)}
    LaunchedEffect(Unit){
        while(true){
            sharedState=withContext(Dispatchers.IO){SharedMdoAi.state(c)}
            kotlinx.coroutines.delay(2000)
        }
    }
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null&&!busy){
            busy=true;progress=0;message="Importazione modello…"
            scope.launch {
                val result=withContext(Dispatchers.IO){runCatching{LocalAi.importModel(c,uri){pct->scope.launch{progress=pct}}}}
                ready=LocalAi.ready(c);busy=false
                message=if(result.isSuccess)"Modello pronto" else result.exceptionOrNull()?.message?:"Importazione non riuscita"
            }
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("MDO AI · Gemma 3 1B",style=MaterialTheme.typography.titleMedium)
        Text(when(sharedState){
            SharedMdoAi.State.READY->"Collegata · modello pronto"
            SharedMdoAi.State.MISSING->"Installa MDO AI da MDO App Store"
            SharedMdoAi.State.NOT_AUTHORIZED->"Apri MDO AI e autorizza Acqua nella sezione Modello"
            SharedMdoAi.State.MODEL_MISSING->"Apri MDO AI e importa il modello leggero"
            SharedMdoAi.State.UNAVAILABLE->"Verifica la connessione locale con MDO AI"
        },style=MaterialTheme.typography.bodyMedium)
        Button(onClick={SharedMdoAi.open(c)},modifier=Modifier.fillMaxWidth()){Text(if(sharedState==SharedMdoAi.State.MISSING)"Scarica MDO AI" else "Apri MDO AI")}
        Text("Un solo modello da circa 584 MB per le app MDO. Supporta richieste testuali offline.",style=MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){
            Text("Preferisci AI locale",modifier=Modifier.weight(1f))
            Switch(checked=prefer,onCheckedChange={prefer=it;AcquaLocalAi.setPreferred(c,it)},enabled=!busy)
        }
        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
        Text("Vision locale · Gemma 4 E2B",style=MaterialTheme.typography.titleMedium)
        Text(when{!supported->"Richiede Android ARM64 e circa 8 GB di RAM";ready->"Installato · Offline";else->"Modello separato dall’APK · circa 2,6 GB"},style=MaterialTheme.typography.bodyMedium)
        Text("Chat, foto ed etichette elaborate sul dispositivo. I dati non vengono inviati al cloud durante l'inferenza locale.",style=MaterialTheme.typography.bodySmall)
        if(supported){
            OutlinedButton(onClick={c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(LocalAi.MODEL_URL)))},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Scarica modello Vision")}
            Button(onClick={pick.launch(arrayOf("*/*"))},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Importa modello Vision")}
        }else Text("Vision locale non disponibile su questo dispositivo. Usa MDO AI per il testo.",style=MaterialTheme.typography.bodySmall)
        if(ready)OutlinedButton(onClick={busy=true;scope.launch{withContext(Dispatchers.IO){LocalAi.remove(c)};ready=false;busy=false;message="Modello rimosso"}},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Rimuovi modello")}
        if(busy){LinearProgressIndicator(progress={progress/100f},modifier=Modifier.fillMaxWidth());Text("$progress%")}
        if(message.isNotEmpty())Text(message,style=MaterialTheme.typography.bodySmall)
        Text("Per usare Gemini, disattiva Preferisci AI locale e configura la chiave API. Nessun invio al cloud automatico.",style=MaterialTheme.typography.bodySmall)
    }
}
