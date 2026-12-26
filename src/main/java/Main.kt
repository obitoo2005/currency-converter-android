@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package app.rates.pocket

import android.os.Bundle
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.Brush
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat

class Main:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs=getSharedPreferences("demo", MODE_PRIVATE)
        setContent {
            var theme by remember { mutableStateOf(prefs.getString("theme","System") ?: "System") }
            val dark=theme=="Dark" || theme=="System" && isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val colors=if(dark) darkColorScheme(primary=Color(0xff79b5ff),onPrimary=Color.Black,
                background=Color.Black,surface=Color.Black,surfaceContainer=Color(0xff1c1d20),
                onSurface=Color(0xfff6f7f9),onSurfaceVariant=Color(0xffbdc1ca),outlineVariant=Color(0xff414348))
            else lightColorScheme(primary=Color(0xff005dc8),background=Color.White,surface=Color.White,
                surfaceContainer=Color(0xfff4f4f7),onSurface=Color(0xff17181b),
                onSurfaceVariant=Color(0xff50545c),outlineVariant=Color(0xffd6d9df))
            MaterialTheme(colorScheme=colors) {
                Surface(Modifier.fillMaxSize()) {
                    App(theme,dark){ theme=it; prefs.edit().putString("theme",it).apply() }
                }
            }
        }
    }
}
const val stamp="Demo · 23 Dec 2026, 08:30 UTC"
val wide=Modifier.fillMaxWidth()
@Composable fun Hint(label:String) {
    Text(label,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=14.sp)
}
@Composable fun Heading(label:String) {
    Text(label,Modifier.padding(top=16.dp,bottom=8.dp),fontSize=20.sp,fontWeight=FontWeight.Bold)
}
@Composable fun Filters(names:List<String>,current:String,onSelect:(String)->Unit) {
    val c=MaterialTheme.colorScheme
    Row(wide.background(c.surfaceContainer,CircleShape).padding(4.dp)) {
        names.forEach { name ->
            val chosen=current==name
            Box(Modifier.weight(1f).heightIn(min=48.dp).clip(CircleShape)
                .background(if(chosen)c.surface else Color.Transparent)
                .semantics { selected=chosen }.clickable { onSelect(name) },contentAlignment=Alignment.Center) {
                Text(name,fontWeight=FontWeight.Medium,fontSize=14.sp,color=if(chosen)c.primary else c.onSurface)
            }
        }
    }
}
@Composable fun Amount(value:String,label:String,mod:Modifier,onEdit:(String)->Unit) {
    val c=MaterialTheme.colorScheme
    Box(mod.heightIn(min=52.dp),contentAlignment=Alignment.CenterEnd) {
        BasicTextField(value,{ raw ->
            val s=raw.replace(',','.').replace('٫','.').map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
            if(s.length<=36 && s.matches(Regex("[0-9]*[.]?[0-9]*"))) onEdit(s)
        },wide.semantics { contentDescription=label },singleLine=true,
            textStyle=TextStyle(color=c.onSurface,fontSize=if(value.length>9)24.sp else 34.sp,
                textAlign=TextAlign.End,fontWeight=FontWeight.SemiBold,fontFeatureSettings="tnum"),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),cursorBrush=SolidColor(c.primary))
    }
}
@Composable fun App(theme:String,dark:Boolean,appearance:(String)->Unit) {
    val ctx=LocalContext.current
    val prefs=remember { ctx.getSharedPreferences("demo",0) }
    val clip=LocalClipboardManager.current
    val focus=LocalFocusManager.current
    val colors=MaterialTheme.colorScheme
    val tabs=listOf("Convert","Markets","Saved")
    val icons=listOf(Icons.Rounded.SwapHoriz,Icons.Rounded.BarChart,Icons.Rounded.Bookmark)
    var tab by rememberSaveable { mutableStateOf("Convert") }
    var filter by rememberSaveable { mutableStateOf("FX") }
    var from by rememberSaveable { mutableStateOf("USD") }
    var to by rememberSaveable { mutableStateOf("PKR") }
    var amount by rememberSaveable { mutableStateOf("100") }
    var shares by rememberSaveable { mutableStateOf("2") }
    var currency by rememberSaveable { mutableStateOf("PKR") }
    var sheet by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("Currencies") }
    var reduce by remember { mutableStateOf(prefs.getBoolean("reduce",false)) }
    var saved by remember { mutableStateOf(prefs.getStringSet("saved",emptySet())?.toSet().orEmpty()) }
    var recent by remember { mutableStateOf(prefs.getString("recent","").orEmpty().split(",").filter { it.isNotEmpty() }) }
    val pair="$from/$to"
    val result=convert(amount,from,to)
    val answer=show(result,to)
    val scrolls=listOf(rememberScrollState(),rememberScrollState(),rememberScrollState())
    fun rememberPair(key:String) {
        recent=(listOf(key)+recent).distinct().take(6)
        prefs.edit().putString("recent",recent.joinToString(",")).apply()
    }
    fun open(key:String) {
        focus.clearFocus()
        sheet=key
    }
    fun use(key:String) {
        from=key.substringBefore("/")
        to=key.substringAfter("/","USD")
        rememberPair("$from/$to")
        tab="Convert"
        open("")
    }
    @Composable fun Bookmark(key:String) {
        val marked=key in saved
        IconButton({
            saved=if(marked)saved-key else saved+key
            prefs.edit().putStringSet("saved",saved).apply()
        }) {
            Icon(if(marked)Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                if(marked)"Remove from saved" else "Save quote",tint=colors.primary)
        }
    }
    @Composable fun Selector(code:String,side:String) {
        val select={
            search=""
            group=if(assets[code] in crypto)"Crypto" else "Currencies"
            open(side)
        }
        Column(Modifier.widthIn(max=120.dp).heightIn(min=52.dp).clickable(onClick=select),
            verticalArrangement=Arrangement.Center) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                if(reduce) Text(code,fontSize=19.sp,fontWeight=FontWeight.Bold)
                else Crossfade(code,label="Currency") { Text(it,fontSize=19.sp,fontWeight=FontWeight.Bold) }
                Icon(Icons.Rounded.ExpandMore,null,tint=colors.onSurfaceVariant)
            }
            Hint(assets.getValue(code).name)
        }
    }
    @Composable fun Quote(key:String,quick:Boolean=false) {
        val base=key.substringBefore("/")
        val dest=key.substringAfter("/","USD")
        val asset=assets.getValue(if("/" in key)dest else base)
        val price=show(convert("1",base,dest),dest)
        Row(wide.clickable { if(quick) use(key) else open(key) }.padding(vertical=16.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(key,fontWeight=FontWeight.SemiBold,fontSize=17.sp)
                Hint(asset.name+if(asset in stocks)" · "+asset.symbol else "")
            }
            Column(horizontalAlignment=Alignment.End) {
                Text("$price $dest",fontWeight=FontWeight.Medium)
                if("/" in key && base!="USD")Hint("Demo")
                else Text(asset.change+"% · 1D",fontSize=14.sp,color=if(asset.change.startsWith("+"))
                    (if(dark)Color(0xff61daca) else Color(0xff00796e)) else colors.onSurfaceVariant)
            }
        }
        HorizontalDivider(color=colors.outlineVariant)
    }
    BackHandler(sheet=="" && tab!="Convert") { tab="Convert" }
    var glass by remember { mutableStateOf(prefs.getBoolean("glass",true)) }
    val device=ctx.getSystemService(android.app.ActivityManager::class.java)
    val supported=android.os.Build.VERSION.SDK_INT>=31 && LocalView.current.isHardwareAccelerated && device?.isLowRamDevice!=true
    val typing=WindowInsets.ime.getBottom(LocalDensity.current)>0
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
        val layer=rememberGraphicsLayer()
        val backdrop=remember(layer){Backdrop(layer)}
        val enabled=supported && glass
        val header=if(typing)48.dp else 76.dp
        Column(Modifier.fillMaxSize().then(backdrop.capture(enabled)).background(colors.surface)
            .verticalScroll(scrolls[tabs.indexOf(tab)]).padding(top=header,bottom=if(typing)8.dp else 112.dp)) {
            when(tab) {
                "Convert" -> {
                    Column(wide.background(colors.surfaceContainer,RoundedCornerShape(22.dp)).padding(16.dp)) {
                        Row(wide,verticalAlignment=Alignment.CenterVertically) {
                            Selector(from,"From")
                            Amount(amount,"Amount in $from",Modifier.weight(1f)){amount=it}
                        }
                        Row(wide,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(Modifier.weight(1f))
                            IconButton({
                                rememberPair(pair)
                                val old=from
                                from=to
                                to=old
                                amount=result.stripTrailingZeros().toPlainString()
                            },Modifier.background(colors.surface,CircleShape)) {
                                Icon(Icons.Rounded.SwapVert,"Swap",tint=colors.primary)
                            }
                            HorizontalDivider(Modifier.weight(1f))
                        }
                        Row(wide,verticalAlignment=Alignment.CenterVertically) {
                            Selector(to,"To")
                            Box(Modifier.weight(1f),contentAlignment=Alignment.CenterEnd) {
                                SelectionContainer {
                                    Text(answer,fontSize=if(answer.length>10)23.sp else 34.sp,
                                        fontWeight=FontWeight.SemiBold,textAlign=TextAlign.End,
                                        style=TextStyle(fontFeatureSettings="tnum"))
                                }
                            }
                        }
                    }
                    Row(wide.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).heightIn(min=48.dp).clickable { open(pair) }) {
                            Text("1 $from = "+show(convert("1",from,to),to)+" $to",fontWeight=FontWeight.Medium)
                            Hint(stamp)
                        }
                        Bookmark(pair)
                        IconButton({
                            clip.setText(AnnotatedString(answer.replace(",","")))
                            Toast.makeText(ctx,"Copied",Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Rounded.ContentCopy,"Copy result",tint=colors.primary) }
                    }
                    if(recent.any { it!=pair }) {
                        Heading("Recent pairs")
                        recent.filter { it!=pair }.forEach { Quote(it,true) }
                    }
                }
                "Markets" -> {
                    Hint(stamp)
                    Spacer(Modifier.height(14.dp))
                    Filters(listOf("FX","Crypto","Stocks"),filter){filter=it}
                    when(filter) {
                        "FX" -> cash.drop(1).forEach { Quote("USD/"+it.code) }
                        "Crypto" -> crypto.forEach { Quote(it.code) }
                        else -> stocks.forEach { Quote(it.code) }
                    }
                }
                else -> {
                    Hint(stamp)
                    if(saved.isEmpty()) {
                        Heading("No saved quotes yet")
                        Hint("Tap the bookmark on a pair or a market quote.")
                        TextButton({ tab="Markets" }) { Text("Browse markets") }
                    }
                    saved.forEach { Quote(it) }
                }
            }
        }
        Row(wide.height(header),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Brush.verticalGradient(
                listOf(colors.surface,colors.surface,colors.surface.copy(alpha=.94f),Color.Transparent))),
                contentAlignment=Alignment.CenterStart) {
                Text(tab,fontWeight=FontWeight.Bold,fontSize=30.sp)
            }
            GlassControl(backdrop,enabled,dark,Modifier.size(48.dp)) {
                IconButton({ open("Settings") }) { Icon(Icons.Rounded.Settings,"Settings") }
            }
        }
        if(!typing) GlassControl(backdrop,enabled,dark,Modifier.align(Alignment.BottomCenter).padding(bottom=14.dp)) {
            Row(wide.padding(6.dp)) {
                tabs.forEachIndexed { i,name ->
                    val chosen=tab==name
                    val tint=if(chosen)colors.primary else colors.onSurface
                    Column(Modifier.weight(1f).clip(CircleShape)
                        .background(if(chosen)colors.primary.copy(alpha=.09f) else Color.Transparent)
                        .semantics { selected=chosen }.clickable { tab=name }.padding(vertical=8.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(icons[i],null,tint=tint)
                        Text(name,fontSize=13.sp,color=tint,fontWeight=FontWeight.Medium)
                    }
                }
            }
        }
    }
    if(sheet.isNotEmpty()) {
        val key=sheet
        ModalBottomSheet(onDismissRequest={sheet=""},containerColor=colors.surface,
            sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(wide.verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(bottom=36.dp)) {
                when(key) {
                    "Settings" -> {
                        Heading("Appearance")
                        Filters(listOf("System","Light","Dark"),theme,appearance)
                        Row(wide.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text("Reduce motion",Modifier.weight(1f))
                            Switch(reduce,{ reduce=it; prefs.edit().putBoolean("reduce",it).apply() })
                        }
                        Row(wide,verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Liquid glass")
                                Hint(if(supported)"Blur behind floating controls" else "Solid controls on this device")
                            }
                            Switch(glass && supported,{ glass=it; prefs.edit().putBoolean("glass",it).apply() },enabled=supported)
                        }
                        Hint("Offline demo · All quotes are fictional.")
                    }
                    "From","To" -> {
                        Heading("Select asset")
                        Filters(listOf("Currencies","Crypto"),group){ group=it }
                        OutlinedTextField(search,{search=it},wide.padding(vertical=10.dp),
                            label={Text("Search name, code or symbol")},singleLine=true)
                        val rec=recent.flatMap { it.split("/") }
                        val options=(if(group=="Crypto")crypto else cash)
                            .filter { (it.code+" "+it.name+" "+it.symbol).contains(search.trim(),true) }
                            .sortedBy { rec.indexOf(it.code).let { i -> if(i<0)100 else i } }
                        if(options.isEmpty())Hint("No matching assets")
                        options.forEach { asset ->
                            Row(wide.clickable {
                                rememberPair(pair)
                                if(key=="From")from=asset.code else to=asset.code
                                open("")
                            }.padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically) {
                                Text(asset.code,Modifier.widthIn(min=72.dp),fontWeight=FontWeight.Bold)
                                Text(asset.name,Modifier.weight(1f))
                                if(asset.code==(if(key=="From")from else to)) Icon(Icons.Rounded.Check,"Selected",tint=colors.primary)
                            }
                        }
                    }
                    else -> {
                        val a=key.substringBefore("/")
                        val b=key.substringAfter("/","USD")
                        val item=assets.getValue(a)
                        Row(wide,verticalAlignment=Alignment.CenterVertically) {
                            Text(key,Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.Bold)
                            Bookmark(key)
                        }
                        Hint(item.name+if(item in stocks)" · "+item.symbol else "")
                        Heading(show(convert("1",a,b),b)+" $b")
                        Hint("Demo · Fictional sample quotes")
                        Hint("23 Dec 2026, 08:30:00 UTC")
                        if(item in stocks) {
                            Heading("Share quantity")
                            Amount(shares,"Share quantity",wide.background(colors.surfaceContainer,
                                RoundedCornerShape(16.dp)).padding(horizontal=14.dp)){shares=it}
                            Heading("Display currency")
                            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                cash.forEach { asset ->
                                    FilterChip(currency==asset.code,{currency=asset.code},{Text(asset.code)})
                                }
                            }
                            Hint("Estimated value")
                            Heading(show(convert(shares,a,currency),currency)+" $currency")
                            if(currency!="USD")Hint("FX · $stamp")
                        } else TextButton({ use(key) }) { Text("Open in Convert") }
                    }
                }
            }
        }
    }
}
