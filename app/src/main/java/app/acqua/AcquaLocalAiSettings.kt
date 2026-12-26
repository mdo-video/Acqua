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
    var consent by remember { mutableStateOf(false) }
    var visionExpanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    val supported=LocalAi.supported(c)
    var shared by remember{mutableStateOf(SharedMdoAi.Status())}
    LaunchedEffect(Unit){
        while(true){
            shared=withContext(Dispatchers.IO){SharedMdoAi.status(c)}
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
        Text("MDO AI",style=MaterialTheme.typography.titleMedium)
        Text("Gemma offline · "+when(shared.state){
            SharedMdoAi.State.READY->"Pronto"
            SharedMdoAi.State.MODEL_MISSING->"Modello non installato"
            SharedMdoAi.State.MISSING->"MDO AI non installata"
            SharedMdoAi.State.NOT_AUTHORIZED->"Acqua non autorizzata"
            SharedMdoAi.State.UNAVAILABLE->"Collegamento non disponibile"
        },style=MaterialTheme.typography.bodyMedium)
        Text("Gemini online · "+shared.cloudLabel(),style=MaterialTheme.typography.bodyMedium,
            color=if(shared.cloudReady)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick={SharedMdoAi.open(c)},modifier=Modifier.fillMaxWidth()){Text(if(shared.state==SharedMdoAi.State.MISSING)"Scarica MDO AI" else "Apri MDO AI")}
        Text("Configura e autorizza i motori una sola volta in MDO AI. Nessuna chiave API in Acqua.",style=MaterialTheme.typography.bodySmall)
        Text("Motore per la chat",style=MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            FilterChip(selected=prefer,onClick={prefer=true;AcquaLocalAi.setPreferred(c,true)},label={Text("Gemma offline")},modifier=Modifier.weight(1f))
            FilterChip(selected=!prefer,onClick={if(prefer)consent=true},label={Text("Gemini online")},modifier=Modifier.weight(1f))
        }
        Text(if(prefer)"Solo elaborazione locale. Nessun invio al cloud."
            else "Gemini elabora i messaggi e i riepiloghi essenziali del diario. Se non disponibile, usa Gemma.",style=MaterialTheme.typography.bodySmall)
        if(consent)AlertDialog(onDismissRequest={consent=false},title={Text("Usare Gemini online?")},
            text={Text("Le richieste della chat e un riepilogo del diario possono essere elaborati da Google tramite MDO AI. Le foto restano sul dispositivo; le singole bevute e il profilo non vengono aggiunti dal diario. Le richieste automatiche del piano richiedono un consenso separato. Puoi tornare a Gemma in qualsiasi momento.")},
            confirmButton={TextButton(onClick={prefer=false;AcquaLocalAi.setPreferred(c,false);consent=false}){Text("Consenti")}},
            dismissButton={TextButton(onClick={consent=false}){Text("Annulla")}})
        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            Text("Foto ed etichette · facoltativo",modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            TextButton(onClick={visionExpanded=!visionExpanded}){Text(if(visionExpanded)"Chiudi" else "Opzioni")}
        }
        Text(if(ready)"Vision offline pronta" else "Solo per il riconoscimento delle immagini; non serve alla chat testuale.",style=MaterialTheme.typography.bodySmall)
        if(visionExpanded){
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
        }
    }
}
