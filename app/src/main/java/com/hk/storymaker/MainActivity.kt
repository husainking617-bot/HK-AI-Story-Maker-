package com.hk.storymaker

import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.graphics.Color
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.AbsoluteSizeSpan
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.content.Context
import java.security.MessageDigest
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.Effects
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings
import androidx.media3.effect.TextOverlay
import java.io.File
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class StoryScene(val id: Int, val text: String, val image: Uri? = null, val video: Uri? = null)

@UnstableApi
private class FixedSceneCaptionOverlay(
    private val caption: String
) : TextOverlay() {
    override fun getText(presentationTimeUs: Long): SpannableString {
        val safeCaption = SceneCaptionFormatter.format(caption)
        return SpannableString(safeCaption).apply {
            if (length > 0) {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, length, 0)
                setSpan(BackgroundColorSpan(Color.argb(205, 0, 0, 0)), 0, length, 0)
                setSpan(AbsoluteSizeSpan(28), 0, length, 0)
            }
        }
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        return OverlaySettings.Builder()
            .setBackgroundFrameAnchor(0f, -0.82f)
            .setOverlayFrameAnchor(0f, -1f)
            .setScale(0.9f, 0.9f)
            .build()
    }
}

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PinGate { StoryMakerScreen() } }
    }
}

@Composable
private fun PinGate(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("hk_private_lock", Context.MODE_PRIVATE) }
    var savedHash by remember { mutableStateOf(prefs.getString("pin_hash", null)) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Apna 4-digit PIN set karein.") }

    fun digest(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    if (unlocked) {
        content()
    } else {
        MaterialTheme {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("H.K PRIVATE LOCK", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (savedHash == null) "Pehli baar app khol rahe hain. Apna 4-digit PIN banayein."
                    else "App kholne ke liye apna PIN daalein.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                if (savedHash == null) {
                    OutlinedTextField(
                        value = firstPin,
                        onValueChange = { firstPin = it.filter(Char::isDigit).take(4) },
                        label = { Text("Naya 4-digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter(Char::isDigit).take(4) },
                        label = { Text("PIN dobara daalein") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (firstPin.length != 4) message = "PIN bilkul 4 digits ka hona chahiye."
                            else if (firstPin != confirmPin) message = "Dono PIN match nahi hue."
                            else {
                                val hash = digest(firstPin)
                                prefs.edit().putString("pin_hash", hash).apply()
                                savedHash = hash
                                unlocked = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = firstPin.length == 4 && confirmPin.length == 4
                    ) { Text("Set PIN & open app") }
                } else {
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { enteredPin = it.filter(Char::isDigit).take(4) },
                        label = { Text("4-digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (digest(enteredPin) == savedHash) {
                                unlocked = true
                            } else {
                                enteredPin = ""
                                message = "PIN galat hai. Dobara koshish karein."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enteredPin.length == 4
                    ) { Text("Unlock app") }
                }
                Spacer(Modifier.height(10.dp))
                Text(message, style = MaterialTheme.typography.bodySmall)
                Text(
                    "PIN isi phone par save hota hai; GitHub source mein PIN nahi rakha jata.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}


private fun buildOfflineStory(topic: String, language: String, genre: String, duration: String): List<String> {
    val subject = topic.trim().ifBlank {
        when (language) {
            "English" -> "a person with a big dream"
            "Urdu" -> "ایک بڑے خواب والا عام انسان"
            else -> "ek aam insaan ka bada sapna"
        }
    }

    val baseScenes = when (language) {
        "English" -> when (genre) {
            "Adventure" -> listOf(
                "The journey of $subject began with a mysterious message.",
                "Gathering courage, the hero took the first step onto an unfamiliar path.",
                "Along the way, unexpected obstacles and hidden clues appeared.",
                "At a difficult turn, even a trusted companion walked away.",
                "Instead of giving up, the hero paused, thought carefully, and chose another route.",
                "At last, the long-awaited clue was discovered.",
                "But the real test was still ahead: other people needed help.",
                "With courage and clear thinking, the hero brought everyone to safety and learned a lasting lesson."
            )
            "Mystery" -> listOf(
                "Strange events began to happen around $subject every night.",
                "One morning, an old letter appeared near the door.",
                "Inside it was a riddle and a clue that seemed impossible to understand.",
                "The hero began connecting every small detail with patience.",
                "Some people tried to stop the search, but the truth had to be found.",
                "The final clue led to a forgotten place.",
                "The secret revealed there was very different from what anyone had imagined.",
                "Once the truth came out, the confusion finally disappeared."
            )
            "Family" -> listOf(
                "$subject is the story of a family living in a small home.",
                "Life was difficult, yet every family member encouraged the others.",
                "One day, an unexpected problem changed their routine.",
                "Each person decided to help in whatever way they could.",
                "Their small efforts slowly brought hope back into the home.",
                "Working together, they found a practical solution.",
                "That day, everyone understood the value of standing by one another.",
                "The family learned that love, patience, and unity are among life's greatest strengths."
            )
            else -> listOf(
                "$subject is the story of a young person with little money but enormous dreams.",
                "People mocked the difficult circumstances, but the young person kept working quietly.",
                "Every morning began early, with one more step towards the goal.",
                "There were failures, and at times confidence began to fade.",
                "A mother's kind words brought a reminder that success takes time and patience.",
                "The young person learned from mistakes and worked with greater focus.",
                "Slowly, those efforts began to show results and earned the respect of others.",
                "The lesson was clear: circumstances do not decide the future; courage and effort help shape it."
            )
        }
        "Urdu" -> when (genre) {
            "Adventure" -> listOf(
                "$subject کے سفر کا آغاز ایک پراسرار پیغام سے ہوا۔",
                "اس نے ہمت جمع کی اور ایک انجان راستے پر پہلا قدم رکھا۔",
                "راستے میں اسے نئی رکاوٹیں اور پوشیدہ نشانیاں ملیں۔",
                "ایک مشکل موڑ پر اس کا قابلِ اعتماد ساتھی بھی اس سے الگ ہو گیا۔",
                "اس نے ہار ماننے کے بجائے غور کیا اور ایک نیا راستہ اختیار کیا۔",
                "آخرکار اسے وہ نشانی مل گئی جس کا اسے طویل عرصے سے انتظار تھا۔",
                "لیکن اصل امتحان ابھی باقی تھا؛ کچھ لوگوں کو مدد کی ضرورت تھی۔",
                "اس نے ہمت اور سمجھ داری سے سب کو محفوظ نکالا اور ایک اہم سبق سیکھا۔"
            )
            "Mystery" -> listOf(
                "$subject کے آس پاس ہر رات ایک عجیب واقعہ ہونے لگا۔",
                "ایک صبح دروازے کے قریب اسے ایک پرانا خط ملا۔",
                "خط میں ایک پہیلی اور ایک پوشیدہ اشارہ موجود تھا۔",
                "اس نے صبر کے ساتھ ہر چھوٹی نشانی کو آپس میں ملانا شروع کیا۔",
                "کچھ لوگوں نے اسے روکنے کی کوشش کی، مگر اس نے حقیقت جاننے کا فیصلہ کیا۔",
                "آخری نشانی اسے ایک ویران اور پرانی جگہ تک لے گئی۔",
                "وہاں جو راز سامنے آیا، وہ سب کی سوچ سے بالکل مختلف تھا۔",
                "حقیقت معلوم ہوتے ہی سب کی غلط فہمیاں دور ہو گئیں۔"
            )
            "Family" -> listOf(
                "$subject ایک چھوٹے سے گھر میں رہنے والے خاندان کی کہانی ہے۔",
                "گھر میں پریشانیاں تھیں، لیکن سب ایک دوسرے کا حوصلہ بڑھاتے تھے۔",
                "ایک دن اچانک ان کے سامنے ایک بڑی مشکل آ کھڑی ہوئی۔",
                "ہر فرد نے اپنی استطاعت کے مطابق مدد کرنے کا فیصلہ کیا۔",
                "ان کی چھوٹی چھوٹی کوششوں سے امید دوبارہ جاگنے لگی۔",
                "سب نے مل کر مسئلے کا حل تلاش کر لیا۔",
                "اس دن سب کو احساس ہوا کہ ایک دوسرے کا ساتھ کتنا ضروری ہے۔",
                "خاندان نے سیکھا کہ محبت، صبر اور اتحاد بہت بڑی طاقت ہیں۔"
            )
            else -> listOf(
                "$subject ایک ایسے نوجوان کی کہانی ہے جس کے پاس پیسے کم تھے مگر خواب بڑے تھے۔",
                "لوگ اس کے حالات کا مذاق اڑاتے، لیکن وہ خاموشی سے محنت کرتا رہا۔",
                "وہ ہر صبح جلدی اٹھتا اور اپنے مقصد کی طرف ایک نیا قدم بڑھاتا۔",
                "اسے کئی بار ناکامی ملی اور کبھی کبھی اس کا حوصلہ بھی ٹوٹنے لگا۔",
                "اس کی والدہ نے سمجھایا کہ کامیابی کے لیے وقت، صبر اور مستقل مزاجی ضروری ہیں۔",
                "اس نے اپنی غلطیوں سے سبق سیکھا اور پہلے سے زیادہ توجہ کے ساتھ محنت کی۔",
                "آہستہ آہستہ اس کی کوششیں رنگ لائیں اور لوگوں نے اس کی عزت کرنا شروع کر دی۔",
                "اس نے سب کو بتایا کہ حالات نہیں بلکہ انسان کی ہمت اور کوشش اس کا مستقبل بناتی ہے۔"
            )
        }
        else -> when (genre) {
            "Adventure" -> listOf(
                "Ek din $subject ke safar ki shuruaat ek ajeeb paigham se hui.",
                "Usne himmat karke anjaan raaste par pehla qadam rakha.",
                "Raaste mein use mushkilein aur naye raaz mile.",
                "Ek mushkil mod par uske saathi ne uska saath chhod diya.",
                "Usne ghabrane ke bajaye soch samajh kar naya raasta chuna.",
                "Aakhir use woh nishani mili jiska woh kab se intezar kar raha tha.",
                "Lekin asli imtihan abhi baaki tha; use doosron ki madad karni thi.",
                "Usne himmat aur samajhdari se sabko mehfooz nikala aur ek nayi seekh paayi."
            )
            "Mystery" -> listOf(
                "$subject ke aas paas har raat ek ajeeb waqia hone laga.",
                "Ek din use darwaze ke paas ek purana khat mila.",
                "Khat mein ek paheli aur ek chhupa hua ishara tha.",
                "Usne har nishani ko dhyan se jodna shuru kiya.",
                "Logon ne use rokne ki koshish ki, lekin usne sach jaanne ka faisla kiya.",
                "Aakhri nishani use ek purani jagah tak le gayi.",
                "Wahan jo raaz khula, woh uski soch se bilkul alag tha.",
                "Sach saamne aaya to sabki galatfehmi door ho gayi."
            )
            "Family" -> listOf(
                "$subject ek chhote se ghar mein rehne wale parivaar ki kahani hai.",
                "Ghar mein pareshani thi, lekin sab ek doosre ka hausla badhate the.",
                "Ek din achanak unke saamne ek badi mushkil aa khadi hui.",
                "Har shakhs ne apni taraf se madad karne ka faisla kiya.",
                "Chhoti chhoti koshishon se unki umeed dobara jagne lagi.",
                "Unhone milkar mushkil ka hal dhoond nikala.",
                "Us din sabko samajh aaya ke ek doosre ka saath kitna zaroori hai.",
                "Parivaar ne seekha ke mohabbat, sabr aur ekta sabse badi taqat hain."
            )
            else -> listOf(
                "$subject ek aise ladke ki kahani hai jiske paas paisa kam tha, lekin sapne bade the.",
                "Log uski haalat dekh kar uska mazaak banate, magar woh chup chaap mehnat karta raha.",
                "Har subah woh jaldi uthta aur apne maqsad ke liye ek naya qadam badhata.",
                "Kai baar nakaami mili aur uska hausla tootne laga.",
                "Uski maa ne use samjhaya ke kamyabi waqt aur sabr maangti hai.",
                "Usne apni galtiyon se seekha aur pehle se zyada mehnat shuru kar di.",
                "Dheere dheere uski koshish rang laayi aur log uski izzat karne lage.",
                "Usne sabko bataya ke halaat nahi, insaan ki himmat uska mustaqbil banati hai."
            )
        }
    }

    val details = when (language) {
        "English" -> listOf(
            "The hero looked carefully at the situation and understood that every decision has consequences.",
            "Many questions came to mind, but instead of rushing, the hero tried to understand the facts.",
            "Every small detail was remembered because it might become useful later.",
            "Even in a difficult moment, advice from trusted people was heard and mistakes were corrected.",
            "The hero did not give up and worked through each problem one step at a time.",
            "This experience showed that planning is not enough; the right action matters too.",
            "Looking back, the hero finally understood the true value of the journey and the effort it took.",
            "In the end, the lesson was shared with others so they could make wiser choices."
        )
        "Urdu" -> listOf(
            "اس نے اپنے اردگرد کے حالات کا غور سے جائزہ لیا اور سمجھا کہ ہر فیصلے کا ایک نتیجہ ہوتا ہے۔",
            "اس کے ذہن میں کئی سوال آئے، مگر اس نے جلد بازی کے بجائے حقیقت اور ثبوت کو سمجھنے کی کوشش کی۔",
            "وہ ہر چھوٹی بات یاد رکھتا رہا، کیونکہ اسے معلوم تھا کہ آگے چل کر یہی باتیں کام آئیں گی۔",
            "مشکل وقت میں بھی اس نے اپنے قریبی لوگوں کی بات سنی اور اپنی غلطی درست کرنے کی کوشش کی۔",
            "اس نے ہمت نہیں ہاری اور ایک ایک کر کے اپنے مسائل کا حل تلاش کرتا رہا۔",
            "اس تجربے نے اسے سکھایا کہ صرف سوچنا کافی نہیں، صحیح وقت پر عمل کرنا بھی ضروری ہے۔",
            "جب اس نے پیچھے مڑ کر دیکھا تو اسے اپنی محنت اور سفر کی اصل قدر سمجھ آئی۔",
            "آخر میں اس نے اپنا سبق دوسروں کے ساتھ بانٹا تاکہ وہ بھی بہتر فیصلے کر سکیں۔"
        )
        else -> listOf(
            "Usne apne aas paas ke halaat ko gaur se dekha aur samjha ke har faisle ka ek asar hota hai.",
            "Uske zehan mein kai sawaal aaye, lekin usne jaldbazi ke bajaye saboot aur sach ko samajhna chaha.",
            "Woh har chhoti baat yaad rakhta gaya, kyunki use maloom tha ke aage yehi baatein kaam aayengi.",
            "Mushkil waqt mein bhi usne apne qareebi logon ki baat suni aur apni galti sudharne ki koshish ki.",
            "Usne himmat nahi haari aur ek ek karke apne saamne aane wale maslon ka hal dhoondta raha.",
            "Is tajurbe ne use sikhaya ke sirf sochna kaafi nahi, sahi waqt par amal karna bhi zaroori hai.",
            "Jab usne peeche mud kar dekha to use apni mehnat aur safar ki asli qeemat samajh aayi.",
            "Aakhir mein usne apni seekh doosron ke saath baanti taake woh bhi behtar faisle kar saken."
        )
    }
    val targetMinutes = when (duration) {
        "5 minutes" -> 5
        "3 minutes" -> 3
        else -> 2
    }
    val expansionBanks = when (language) {
        "English" -> listOf(
            listOf("The hero listened carefully, compared the choices, and understood what each person truly needed.", "A small setback became a useful lesson and revealed what still needed to improve.", "Instead of expecting an easy answer, the hero asked questions and checked every important detail.", "The people nearby noticed the change and offered practical help.", "Progress was not immediate, but a steady routine made the difficult task feel possible.", "The hero remembered the original purpose and stayed focused during uncertainty.", "Each new challenge required patience, clear communication, and a willingness to learn.", "By sharing responsibility, the group discovered strengths no one had noticed before."),
            listOf("There were moments of doubt, yet the hero reviewed the plan and chose one useful action at a time.", "A conversation with a trusted person brought a fresh point of view and helped avoid a rushed decision.", "The next attempt was more thoughtful because earlier mistakes had become valuable experience.", "Even when the result seemed far away, the hero kept promises and treated others with respect.", "The situation changed as people worked together, shared what they knew, and stayed calm.", "The hero learned to separate facts from rumours and make decisions based on what was known.", "Small improvements added up, and the team became more confident with every completed step.", "The journey showed that real progress includes helping others, not only reaching a personal goal."),
            listOf("When another difficulty appeared, the hero did not panic and first made sure everyone was safe.", "A clear plan gave each person a role, so the work could continue without confusion.", "The hero accepted helpful advice, corrected weak parts, and tried again with renewed confidence.", "What once looked impossible became manageable after the problem was divided into smaller tasks.", "The people involved began trusting one another because actions matched the promises they had made.", "The experience reminded everyone that courage also means admitting mistakes and asking for help.", "At every stage, the hero considered the effect of each choice on the people around them.", "The final outcome mattered, but honesty, patience, and teamwork mattered just as much.")
        )
        "Urdu" -> listOf(
            listOf("اس نے ہر بات غور سے سنی، مختلف راستوں کا جائزہ لیا اور لوگوں کی ضرورت کو سمجھنے کی کوشش کی۔", "ایک چھوٹی ناکامی بھی سبق بن گئی، کیونکہ اس سے بہتری کی ضرورت واضح ہو گئی۔", "اس نے آسان جواب تلاش کرنے کے بجائے سوال کیے اور ہر اہم بات کی تحقیق کی۔", "قریب رہنے والے لوگوں نے اس کی تبدیلی محسوس کی اور عملی مدد کی پیشکش کی۔", "کامیابی فوراً نہیں ملی، لیکن مستقل مزاجی نے مشکل کام کو ممکن بنا دیا۔", "اس نے اپنے اصل مقصد کو یاد رکھا اور مشکل وقت میں اپنی توجہ قائم رکھی۔", "ہر نئے امتحان میں صبر، اچھی گفتگو اور سیکھنے کا جذبہ ضروری تھا۔", "ذمہ داریاں بانٹنے سے سب کو اپنی صلاحیتوں کا پتا چلا۔"),
            listOf("کبھی کبھی دل میں شک پیدا ہوا، مگر اس نے منصوبے پر نظر ڈالی اور ایک ایک قدم اٹھایا۔", "ایک مخلص شخص سے گفتگو نے نیا زاویہ دیا اور جلد بازی سے بچا لیا۔", "پچھلی غلطیوں سے سبق ملنے کے بعد اس کی اگلی کوشش بہتر تھی۔", "نتیجہ دور نظر آنے کے باوجود اس نے اپنا وعدہ پورا کیا اور دوسروں کی عزت کی۔", "لوگوں نے مل کر کام کیا، اپنی معلومات بانٹیں اور مشکل وقت میں سکون قائم رکھا۔", "اس نے افواہوں اور حقیقت میں فرق کرنا سیکھا اور معلوم باتوں کی بنیاد پر فیصلہ کیا۔", "چھوٹی بہتریوں نے مل کر سب کے اعتماد میں اضافہ کر دیا۔", "اس سفر نے سکھایا کہ حقیقی کامیابی میں دوسروں کی مدد بھی شامل ہوتی ہے۔"),
            listOf("جب ایک اور مشکل سامنے آئی تو اس نے گھبرانے کے بجائے سب کی حفاظت کو پہلی ترجیح دی۔", "واضح منصوبے کے مطابق ہر شخص کو ذمہ داری ملی اور کام بغیر الجھن کے جاری رہا۔", "اس نے اچھی نصیحت قبول کی، کمزور پہلو درست کیے اور نئے حوصلے سے دوبارہ کوشش کی۔", "جو مسئلہ ناممکن لگتا تھا، اسے چھوٹے حصوں میں تقسیم کر کے حل کرنا آسان ہو گیا۔", "لوگوں کا اعتماد بڑھا کیونکہ ان کے عمل ان کے وعدوں کے مطابق تھے۔", "اس تجربے نے بتایا کہ بہادری کا مطلب اپنی غلطی ماننا اور مدد طلب کرنا بھی ہے۔", "ہر مرحلے پر اس نے سوچا کہ اس کے فیصلوں سے دوسروں پر کیا اثر پڑے گا۔", "منزل اہم تھی، مگر راستے میں سچائی، صبر اور تعاون بھی اتنے ہی اہم ثابت ہوئے۔")
        )
        else -> listOf(
            listOf("Usne sabki baat dhyan se suni, alag raaston ko samjha aur dekha ke kis ko kis cheez ki zaroorat hai.", "Ek chhoti nakaami bhi sabaq ban gayi, kyunki usse pata chala ke kahan behtari laani hai.", "Aasaan jawab dhoondhne ke bajaye usne sawaal kiye aur zaroori baaton ki jaanch ki.", "Aas paas ke logon ne uski tabdeeli dekhi aur apni taraf se madad karne lage.", "Taraqqi foran nahi hui, lekin roz ki mehnat ne mushkil kaam ko mumkin bana diya.", "Usne apna asal maqsad yaad rakha aur pareshani mein bhi tawajjoh banaye rakhi.", "Har naye imtihan mein sabr, saaf baat aur seekhne ka jazba zaroori tha.", "Zimmedari baantne se sabko apni chhupi salahiyat samajh aayi."),
            listOf("Kabhi kabhi uske dil mein shak aaya, lekin usne plan dekha aur ek ek karke sahi qadam uthaya.", "Ek bharosemand shakhs se baat karke use naya mashwara mila aur jaldbazi se bach gaya.", "Pichhli galtiyon se seekh kar uski agli koshish pehle se zyada behtar hui.", "Manzil door hone ke bawajood usne apna wada nibhaya aur doosron ki izzat ki.", "Logon ne milkar kaam kiya, apni maloomat baanti aur mushkil waqt mein hausla rakha.", "Usne afwah aur sach mein farq samjha aur haqeeqat par faisla karna seekha.", "Chhoti behtariyon ne milkar sabka bharosa badha diya.", "Is safar ne sikhaya ke asli kamyabi mein doosron ki madad bhi shamil hoti hai."),
            listOf("Jab ek aur mushkil saamne aayi to woh ghabraya nahi aur sabki hifazat ko pehle rakha.", "Saaf plan ke mutabiq har shakhs ko zimmedari mili aur kaam bina uljhan ke chalta raha.", "Usne achha mashwara maana, kamzor pehlu sudhaare aur naye hausle se dobara koshish ki.", "Jo masla namumkin lagta tha, use chhote hisson mein baant kar hal karna aasaan ho gaya.", "Logon ka bharosa badha kyunki unke kaam unke waadon ke mutabiq the.", "Is tajurbe ne bataya ke bahaduri ka matlab apni galti maanna aur madad maangna bhi hai.", "Har marhale par usne socha ke uske faislon ka doosron par kya asar padega.", "Manzil zaroori thi, lekin sachchai, sabr aur mil jul kar kaam karna bhi utna hi zaroori tha.")
        )
    }
    return baseScenes.mapIndexed { index, line ->
        val extra = expansionBanks.take(targetMinutes - 2).joinToString(" ") { bank -> bank[index] }
        "$line ${details[index]} $extra".trim()
    }
}

private fun getVideoDurationMs(file: File): Long {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(file.absolutePath)
        return retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?: throw IllegalStateException("MP4 duration metadata nahi mili.")
    } finally {
        retriever.release()
    }
}

private fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(Locale.US, totalSeconds / 60L, totalSeconds % 60L)
}
private fun getAudioDurationMs(file: File): Long {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(file.absolutePath)
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/") && format.containsKey(MediaFormat.KEY_DURATION)) {
                return (format.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(1L)
            }
        }
    } finally {
        extractor.release()
    }
    throw IllegalStateException("Narration audio ki duration read nahi ho saki.")
}

private suspend fun synthesizeScene(engine: TextToSpeech, text: String, file: File, utteranceId: String): Boolean =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            // Stop a TTS synthesis that outlives the per-scene timeout or export cancellation.
            engine.stop()
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onStop(id: String?, interrupted: Boolean) {
                if (id == utteranceId && continuation.isActive) continuation.resume(false)
            }
            override fun onDone(id: String?) {
                if (id == utteranceId && continuation.isActive) continuation.resume(true)
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId && continuation.isActive) continuation.resume(false)
            }
            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId && continuation.isActive) continuation.resume(false)
            }
        })
        val result = engine.synthesizeToFile(text, Bundle(), file, utteranceId)
        if (result == TextToSpeech.ERROR && continuation.isActive) continuation.resume(false)
    }

@UnstableApi
@Composable
fun StoryMakerScreen() {
    var language by remember { mutableStateOf("Hindi") }
    var style by remember { mutableStateOf("Cartoon 2D") }
    var duration by remember { mutableStateOf("2 minutes") }
    var storyTopic by remember { mutableStateOf("") }
    var storyDraft by remember { mutableStateOf("") }
    var directorInstruction by remember { mutableStateOf("") }
    var storyGenre by remember { mutableStateOf("Motivation") }
    var voiceGender by remember { mutableStateOf("Male") }
    var voiceSpeed by remember { mutableFloatStateOf(1.0f) }
    var captionsEnabled by remember { mutableStateOf(true) }
    var nextId by remember { mutableIntStateOf(2) }
    var scenes by remember { mutableStateOf(listOf(StoryScene(1, ""))) }
    var pickingForId by remember { mutableIntStateOf(1) }
    var backgroundMusicUri by remember { mutableStateOf<Uri?>(null) }
    var voiceReady by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var previewTitle by remember { mutableStateOf("") }
    var previewFrames by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var previewFrameIndex by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Apni kahani likho, scenes banao aur voice suno.") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(previewFrames) {
        val frames = previewFrames
        if (frames.isNotEmpty()) {
            var frameIndex = 0
            while (true) {
                delay(180L)
                frameIndex = (frameIndex + 1) % frames.size
                val frameBitmap = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(frames[frameIndex].path)
                }
                if (frameBitmap != null) {
                    previewFrameIndex = frameIndex
                    previewBitmap = frameBitmap.asImageBitmap()
                }
            }
        }
    }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result -> voiceReady = result == TextToSpeech.SUCCESS }
        tts = engine
        onDispose { engine.stop(); engine.shutdown(); tts = null }
    }

    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            backgroundMusicUri = uri
            status = "Background music select ho gaya. Export mein video ke saath loop hoga."
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            scenes = if (pickingForId == -1) {
                scenes.map { it.copy(image = uri) }
            } else {
                scenes.map { if (it.id == pickingForId) it.copy(image = uri) else it }
            }
            status = if (pickingForId == -1) "Ek hi image sabhi scenes mein laga di gayi." else "Scene image attach ho gayi."
        }
    }

    fun speak(text: String) {
        val engine = tts
        if (engine == null || !voiceReady) {
            status = "Phone ki Text-to-Speech service abhi ready nahi hai."
            return
        }
        val locale = when (language) {
            "Hindi" -> Locale("hi", "IN")
            "Urdu" -> Locale("ur", "PK")
            else -> Locale.US
        }
        val available = engine.setLanguage(locale)
        // Android TTS engines do not expose a universal gender field. Use a named installed voice when its name identifies the requested gender; otherwise adjust pitch as a fallback.
        val matchingVoice = engine.voices?.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            if (voice.locale.language != locale.language) return@firstOrNull false
            if (voiceGender == "Male") n.contains("male") && !n.contains("female") else if (voiceGender == "Female") n.contains("female") else false
        }
        if (matchingVoice != null) engine.voice = matchingVoice
        engine.setPitch(if (matchingVoice != null || voiceGender == "Default") 1.0f else if (voiceGender == "Male") 0.82f else 1.18f)
        engine.setSpeechRate(voiceSpeed)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "$language voice phone mein available nahi. TTS voice install karein."
        } else {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hk-story-preview")
            status = "Voice preview chal raha hai."
        }
    }

    fun speakFullStory() {
        val engine = tts
        if (engine == null || !voiceReady) {
            status = "Phone ki Text-to-Speech service abhi ready nahi hai."
            return
        }
        val storyParts = scenes.map { it.text.trim() }.filter { it.isNotBlank() }
        if (storyParts.isEmpty()) {
            status = "Pehle scenes mein story likho."
            return
        }
        val locale = when (language) {
            "Hindi" -> Locale("hi", "IN")
            "Urdu" -> Locale("ur", "PK")
            else -> Locale.US
        }
        val available = engine.setLanguage(locale)
        val matchingVoice = engine.voices?.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            if (voice.locale.language != locale.language) return@firstOrNull false
            if (voiceGender == "Male") n.contains("male") && !n.contains("female") else if (voiceGender == "Female") n.contains("female") else false
        }
        if (matchingVoice != null) engine.voice = matchingVoice
        engine.setPitch(if (matchingVoice != null || voiceGender == "Default") 1.0f else if (voiceGender == "Male") 0.82f else 1.18f)
        engine.setSpeechRate(voiceSpeed)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "$language voice phone mein available nahi. TTS voice install karein."
            return
        }
        engine.stop()
        storyParts.forEachIndexed { index, part ->
            engine.speak(
                part,
                if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "hk-full-story-$index"
            )
        }
        status = "Puri story ke ${storyParts.size} scenes ek ke baad ek chal rahe hain."
    }

    fun exportStory() {
        val chosen = scenes.filter { it.text.isNotBlank() }
        if (chosen.isEmpty()) { status = "Pehle story scenes likho."; return }
        val totalWords = chosen.sumOf { scene ->
            scene.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }
        val targetMinutes = when (duration) {
            "3 minutes" -> 3
            "5 minutes" -> 5
            else -> 2
        }
        val minimumWords = kotlin.math.ceil(targetMinutes * 110.0 * voiceSpeed).toInt()
        if (totalWords < minimumWords) {
            status = "Story mein abhi $totalWords words hain. ${duration} ke voiceover ke liye kam se kam lagbhag $minimumWords words likho; phir MP4 export karo."
            return
        }
        if (exporting) return
        val engine = tts
        if (engine == null || !voiceReady) {
            status = "Phone ki Text-to-Speech service ready nahi hai. Pehle voice preview chalao."
            return
        }
        exporting = true
        status = "Free phone TTS se scene voiceover tayyar ho raha hai..."
        scope.launch {
            val locale = when (language) {
                "Hindi" -> Locale("hi", "IN")
                "Urdu" -> Locale("ur", "PK")
                else -> Locale.US
            }
            val languageResult = engine.setLanguage(locale)
            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                exporting = false
                status = "$language voice phone mein available nahi. Phone ki TTS settings mein voice install karein."
                return@launch
            }
            val matchingVoice = engine.voices?.firstOrNull { voice ->
                val n = voice.name.lowercase(Locale.ROOT)
                if (voice.locale.language != locale.language) false
                else if (voiceGender == "Male") n.contains("male") && !n.contains("female")
                else if (voiceGender == "Female") n.contains("female")
                else false
            }
            if (matchingVoice != null) engine.voice = matchingVoice
            engine.setPitch(if (matchingVoice != null || voiceGender == "Default") 1.0f
                else if (voiceGender == "Male") 0.82f else 1.18f)
            engine.setSpeechRate(voiceSpeed)

            val narrationDir = File(context.cacheDir, "hk_narration_${System.currentTimeMillis()}")
            narrationDir.mkdirs()
            val narrationFiles = mutableListOf<File>()
            for ((index, scene) in chosen.withIndex()) {
                status = "Voiceover bana raha hai: scene ${index + 1}/${chosen.size}"
                val audioFile = File(narrationDir, "scene_${index + 1}.wav")
                val ok = try {
                    withTimeoutOrNull(180_000L) {
                        synthesizeScene(engine, scene.text.trim(), audioFile, "hk_export_${index + 1}")
                    } ?: false
                } catch (_: Exception) { false }
                if (!ok || !audioFile.exists() || audioFile.length() == 0L) {
                    narrationFiles.forEach { it.delete() }
                    narrationDir.deleteRecursively()
                    exporting = false
                    status = "Scene ${index + 1} ka voiceover nahi bana. Phone TTS voice/data check karein."
                    return@launch
                }
                narrationFiles.add(audioFile)
            }

            val narrationDurationsMs = try {
                narrationFiles.map { file -> getAudioDurationMs(file) }
            } catch (e: Exception) {
                narrationFiles.forEach { it.delete() }
                narrationDir.deleteRecursively()
                exporting = false
                status = "Narration duration check nahi ho saki: ${e.message}"
                return@launch
            }
            status = "Offline 2D character motion frames bana raha hai..."
            val animationDir = File(context.cacheDir, "hk_animation_${System.currentTimeMillis()}")
            val videoItems = mutableListOf<EditedMediaItem>()
            var previousSceneLastFrame: Uri? = null
            try {
                chosen.forEachIndexed { index, scene ->
                    val visualSceneText = SceneDirectorInstruction.visualText(
                        scene.text, directorInstruction, index + 1
                    )
                    if (scene.video != null) {
                        val aiVideoEffects = if (captionsEnabled) {
                            Effects(
                                emptyList(),
                                listOf(OverlayEffect(listOf(FixedSceneCaptionOverlay(scene.text))))
                            )
                        } else {
                            Effects(emptyList(), emptyList())
                        }

                        // Wan clips are short. Repeat the generated motion clip so this scene
                        // remains visible for the full length of its matching narration.
                        val clipFile = scene.video.path?.let(::File)
                            ?: throw IllegalStateException("AI scene video ka local file path nahi mila.")
                        val clipDurationMs = getVideoDurationMs(clipFile)
                        if (clipDurationMs <= 0L) {
                            throw IllegalStateException("AI scene video ki duration invalid hai.")
                        }
                        var remainingSceneMs = narrationDurationsMs[index]
                        while (remainingSceneMs > 0L) {
                            val segmentDurationMs = minOf(clipDurationMs, remainingSceneMs)
                            val segmentItem = if (segmentDurationMs < clipDurationMs) {
                                MediaItem.Builder()
                                    .setUri(scene.video)
                                    .setClippingConfiguration(
                                        MediaItem.ClippingConfiguration.Builder()
                                            .setEndPositionMs(segmentDurationMs)
                                            .build()
                                    )
                                    .build()
                            } else {
                                MediaItem.fromUri(scene.video)
                            }
                            videoItems.add(
                                EditedMediaItem.Builder(segmentItem)
                                    .setEffects(aiVideoEffects)
                                    .build()
                            )
                            remainingSceneMs -= segmentDurationMs
                        }
                        previousSceneLastFrame = null
                        return@forEachIndexed
                    }
                    val sceneVisual = scene.image ?: AutoSceneIllustrator.render(
                        context, visualSceneText, animationDir, index
                    )
                    val speechEnvelope = WavSpeechEnvelope.read(narrationFiles[index], frameDurationMs = 100)
                    val poseFrames = OfflineCharacterAnimator.renderPoseFrames(
                        context, sceneVisual, animationDir, index, style, visualSceneText, speechEnvelope
                    )
                    val transitionFrames = previousSceneLastFrame?.let { previous ->
                        OfflineCharacterAnimator.blendSceneTransitionFrames(
                            context, previous, poseFrames, animationDir, index
                        )
                    } ?: poseFrames
                    previousSceneLastFrame = poseFrames.lastOrNull()
                    var remainingMs = narrationDurationsMs[index]
                    var frameIndex = 0
                    while (remainingMs > 0) {
                        val frameDurationMs = minOf(100L, remainingMs)
                        val mediaItem = MediaItem.Builder()
                            .setUri(transitionFrames[frameIndex % transitionFrames.size])
                        .setImageDurationMs(frameDurationMs)
                        .build()
                    val sceneEffects = if (captionsEnabled) {
                        Effects(
                            emptyList(),
                            listOf(OverlayEffect(listOf(FixedSceneCaptionOverlay(scene.text))))
                        )
                    } else {
                        Effects(emptyList(), emptyList())
                    }
                    videoItems.add(
                        EditedMediaItem.Builder(mediaItem)
                            .setFrameRate(30)
                            .setEffects(sceneEffects)
                            .build()
                    )
                    remainingMs -= frameDurationMs
                    frameIndex += 1
                }
                }
            } catch (e: Exception) {
                narrationDir.deleteRecursively()
                animationDir.deleteRecursively()
                exporting = false
                status = "Animation frames nahi ban sake: ${e.message ?: "unknown error"}"
                return@launch
            }
            val videoSequence = EditedMediaItemSequence(videoItems)
            val narrationItems = narrationFiles.map { file ->
                EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(file))).build()
            }
            val narrationSequence = EditedMediaItemSequence(narrationItems)
            val musicUri = backgroundMusicUri
            val composition = if (musicUri != null) {
                val musicItem = EditedMediaItem.Builder(MediaItem.fromUri(musicUri)).build()
                val musicSequence = EditedMediaItemSequence(listOf(musicItem), true)
                Composition.Builder(videoSequence, narrationSequence, musicSequence).build()
            } else {
                Composition.Builder(videoSequence, narrationSequence).build()
            }
            val output = File(context.cacheDir, "hk_story_${System.currentTimeMillis()}.mp4")
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        var pendingUri: Uri? = null
                        try {
                            if (!output.exists() || output.length() == 0L) {
                                throw IllegalStateException("Exported MP4 file khaali ya missing hai.")
                            }
                            val expectedDurationMs = narrationDurationsMs.sum()
                            val actualDurationMs = getVideoDurationMs(output)
                            val durationDifferenceMs = kotlin.math.abs(actualDurationMs - expectedDurationMs)
                            val durationReport = "Video ${formatDurationMs(actualDurationMs)} • voice ${formatDurationMs(expectedDurationMs)}"
                            val values = ContentValues().apply {
                                put(MediaStore.Video.Media.DISPLAY_NAME, "HK_Story_${System.currentTimeMillis()}.mp4")
                                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/HK Story Maker")
                                put(MediaStore.Video.Media.IS_PENDING, 1)
                            }
                            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                                ?: throw IllegalStateException("Gallery mein file save nahi ho saki.")
                            pendingUri = uri
                            context.contentResolver.openOutputStream(uri)?.use { sink ->
                                output.inputStream().use { source -> source.copyTo(sink) }
                            } ?: throw IllegalStateException("Video file write nahi hui.")
                            values.clear()
                            values.put(MediaStore.Video.Media.IS_PENDING, 0)
                            val updated = context.contentResolver.update(uri, values, null, null)
                            if (updated <= 0) throw IllegalStateException("Gallery video publish nahi ho saki.")
                            pendingUri = null
                            output.delete()
                            narrationDir.deleteRecursively()
                            animationDir.deleteRecursively()
                            exporting = false
                            status = if (durationDifferenceMs > 1500L) "MP4 save ho gayi. Duration check: $durationReport • mismatch ${durationDifferenceMs}ms; is export ko dobara review karein." else "MP4 ready! $durationReport • voice/video timing match. Gallery > Movies > HK Story Maker mein save ho gayi."
                        } catch (e: Exception) {
                            pendingUri?.let { try { context.contentResolver.delete(it, null, null) } catch (_: Exception) { } }
                            output.delete()
                            exporting = false
                            status = "Video bana, lekin Gallery save error: ${e.message}"
                            narrationDir.deleteRecursively()
                            animationDir.deleteRecursively()
                        }
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        exporting = false
                        status = "Export error: ${exportException.message ?: "unknown error"}"
                        output.delete()
                        narrationDir.deleteRecursively()
                        animationDir.deleteRecursively()
                    }
                })
                .build()
            try {
                transformer.start(composition, output.absolutePath)
            } catch (e: Exception) {
                exporting = false
                status = "Export start nahi hua: ${e.message}"
                output.delete()
                narrationDir.deleteRecursively()
                animationDir.deleteRecursively()
            }
        }
    }

    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("H.K AI Story Maker", style = MaterialTheme.typography.headlineMedium)
                Text("Story studio • Offline scene planning • Auto 2D visuals • Voice narration • MP4 export")
                Text("Smart Story Builder", style = MaterialTheme.typography.titleLarge)
                Text("Topic likho aur ek complete scene-wise story banao. Ye offline template builder hai; internet AI generation nahi.")
                OutlinedTextField(
                    value = storyTopic,
                    onValueChange = { storyTopic = it },
                    label = { Text("Story ka topic / hero / idea") },
                    placeholder = { Text("Misal: gareeb ladka jo mehnat se kamyab hota hai") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = storyDraft,
                    onValueChange = { storyDraft = it },
                    label = { Text("Apni poori story yahan paste ya likho") },
                    placeholder = { Text("Har waqia aur dialogue likho. App jumlon ko alag scenes mein baantega.") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5,
                    maxLines = 12,
                    enabled = !exporting
                )
                Button(
                    onClick = {
                        val planned = StoryScenePlanner.split(storyDraft)
                        if (planned.isEmpty()) status = "Pehle poori story likho ya paste karo."
                        else {
                            scenes = planned.mapIndexed { index, line -> StoryScene(index + 1, line) }
                            nextId = planned.size + 1
                            status = "${planned.size} alag scenes banaye. Ab har scene ka visual check/edit kar sakte ho."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting && storyDraft.isNotBlank()
                ) { Text("Story samjho aur saare scenes banao") }
                OutlinedTextField(
                    value = directorInstruction,
                    onValueChange = { directorInstruction = it },
                    label = { Text("Director se baat / scene instruction") },
                    placeholder = { Text("Misal: Scene 2 mein raat ka mahaul aur baarish chahiye") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    enabled = !exporting
                )
                Text(
                    "Director note selected scene ke visual mood ko badlega (jaise Scene 2 mein raat aur baarish); dialogue/voice wahi rahegi.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text("Story type", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Motivation", "Adventure", "Mystery", "Family").forEach { item ->
                        FilterChip(selected = storyGenre == item, onClick = { storyGenre = item }, label = { Text(item) })
                    }
                }
                Button(
                    onClick = {
                        val generated = buildOfflineStory(storyTopic, language, storyGenre, duration)
                        scenes = generated.mapIndexed { index, line -> StoryScene(index + 1, line) }
                        nextId = generated.size + 1
                        status = "8 story scenes tayyar hain. Ab voice suno ya images lagao."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("Create story & scenes") }
                Text("Language", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Hindi", "Urdu", "English").forEach { item ->
                        FilterChip(selected = language == item, onClick = { language = item }, label = { Text(item) })
                    }
                }
                Text("Visual style", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cartoon 2D").forEach { item ->
                        FilterChip(selected = style == item, onClick = { style = item }, label = { Text(item) })
                    }
                }
                Text("AI scene images internet se generate hoti hain (free shared service; availability/limits change ho sakte hain). Character motion abhi offline 2D hai.", style = MaterialTheme.typography.bodySmall)
                Text("Online AI video generator (free shared GPU)", style = MaterialTheme.typography.titleMedium)
                Text("Internet se Wan 2.2 AI video generator khulega. Free account par ZeroGPU ki daily limit aur waiting queue hoti hai; ye short clips banata hai, poori 2–5 minute film ek baar mein nahi.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://huggingface.co/spaces/zerogpu-aoti/wan2-2-fp8da-aoti-faster")
                                )
                            )
                            status = "Online Wan 2.2 generator browser mein khul raha hai. Free quota use karein; upgrade/payment mat karein."
                        } catch (e: Exception) {
                            status = "Browser nahi khul saka: ${e.message ?: "unknown error"}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("Open free online AI video generator") }
                Text("Voice", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male", "Female", "Default").forEach { item ->
                        FilterChip(selected = voiceGender == item, onClick = { voiceGender = item }, label = { Text(item) })
                    }
                }
                Text("Voice speed: ${"%.1f".format(java.util.Locale.US, voiceSpeed)}x", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = voiceSpeed,
                    onValueChange = { voiceSpeed = it },
                    valueRange = 0.7f..1.5f,
                    steps = 7,
                    enabled = !exporting
                )
                Text("Slow = clear narration • Fast = short narration", style = MaterialTheme.typography.bodySmall)
                Text("Target duration", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("2 minutes", "3 minutes", "5 minutes").forEach { item ->
                        FilterChip(selected = duration == item, onClick = { duration = item }, label = { Text(item) })
                    }
                }
                val currentWordCount = scenes.sumOf { scene ->
                    scene.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                }
                val selectedMinutes = when (duration) {
                    "3 minutes" -> 3
                    "5 minutes" -> 5
                    else -> 2
                }
                val requiredWordCount = kotlin.math.ceil(selectedMinutes * 110.0 * voiceSpeed).toInt()
                Text(
                    "Story length: $currentWordCount / approx. $requiredWordCount words. " +
                        "Export se pehle selected duration ke liye itne words poore karein.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto captions in video", style = MaterialTheme.typography.titleMedium)
                        Text("Har scene ka text video par dikhega.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = captionsEnabled, onCheckedChange = { captionsEnabled = it }, enabled = !exporting)
                }
                OutlinedButton(
                    onClick = { musicPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text(if (backgroundMusicUri == null) "Choose background music" else "Change background music") }
                if (backgroundMusicUri != null) {
                    TextButton(onClick = {
                        backgroundMusicUri = null
                        status = "Background music remove kar diya."
                    }, enabled = !exporting) { Text("Remove background music") }
                }
                Text(
                    if (backgroundMusicUri == null) "Optional: phone se MP3/audio choose karo. Bina music ke bhi video export hoga."
                    else "Music selected: export ke dauran video ke saath loop hoga.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = { pickingForId = -1; imagePicker.launch(arrayOf("image/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("Use one image for all scenes") }
                HorizontalDivider()
                OutlinedButton(
                    onClick = {
                        if (!exporting && scenes.any { it.text.isNotBlank() }) {
                            scope.launch {
                                exporting = true
                                var completed = 0
                                val snapshot = scenes
                                for ((sceneIndex, scene) in snapshot.withIndex()) {
                                    if (scene.text.isBlank()) continue
                                    status = "AI image ${completed + 1} generate ho rahi hai. Free service ka wait lag sakta hai..."
                                    val result = withContext(Dispatchers.IO) {
                                        try {
                                            val visual = SceneDirectorInstruction.visualText(scene.text, directorInstruction, sceneIndex + 1)
                                            Result.success(FreeAiSceneImageGenerator.generate(context, visual, sceneIndex + 1))
                                        } catch (error: Exception) {
                                            Result.failure<Uri>(error)
                                        }
                                    }
                                    val generated = result.getOrNull()
                                    if (generated != null) {
                                        scenes = scenes.map { if (it.id == scene.id) it.copy(image = generated) else it }
                                        completed++
                                    } else {
                                        status = "Scene ${sceneIndex + 1} image error: ${result.exceptionOrNull()?.message ?: "service unavailable"}"
                                        break
                                    }
                                    if (completed < snapshot.count { it.text.isNotBlank() }) {
                                        status = "Scene ${sceneIndex + 1} ready. Free server cooldown ke liye 45 sec wait..."
                                        delay(45_000L)
                                    }
                                }
                                exporting = false
                                if (completed == snapshot.count { it.text.isNotBlank() }) {
                                    status = "Sabhi ${completed} scene images ready hain."
                                } else if (completed > 0) {
                                    status = "${completed} scene images ready. Baaki ke liye free service dobara try karein."
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting && scenes.any { it.text.isNotBlank() }
                ) { Text("Generate AI images for all scenes (free)") }
                Text(
                    "Free server par scene images ek-ek karke banti hain; har image ke baad cooldown ho sakta hai. App khula rakhein.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = {
                        if (!exporting && scenes.any { it.text.isNotBlank() }) {
                            scope.launch {
                                exporting = true
                                val snapshot = scenes
                                var completed = 0
                                var failedScene = 0
                                for ((sceneIndex, scene) in snapshot.withIndex()) {
                                    if (scene.text.isBlank()) continue
                                    val existingVideo = scene.video?.path?.let(::File)
                                    if (existingVideo != null && existingVideo.isFile && existingVideo.length() >= 4096L) {
                                        completed++
                                        status = "Scene ${sceneIndex + 1} ka pehle se bana AI video safe hai; reuse kar raha hoon. ${completed} ready."
                                        continue
                                    }
                                    status = "Wan 2.2 AI video: Scene ${sceneIndex + 1} generate ho raha hai. Free GPU queue mein wait ho sakta hai..."
                                    val result = withContext(Dispatchers.IO) {
                                        try {
                                            val image = scene.image ?: FreeAiSceneImageGenerator.generate(
                                                context,
                                                SceneDirectorInstruction.visualText(scene.text, directorInstruction, sceneIndex + 1),
                                                sceneIndex + 1
                                            )
                                            val prompt = SceneMotionPromptBuilder.build(scene.text, sceneIndex, directorInstruction)
                                            val video = WanImageToVideoClient.generate(context, image, prompt)
                                            Result.success(Pair(image, video))
                                        } catch (error: Exception) {
                                            Result.failure<Pair<Uri, File>>(error)
                                        }
                                    }
                                    val generated = result.getOrNull()
                                    if (generated == null) {
                                        failedScene = sceneIndex + 1
                                        status = "Scene $failedScene par ruk gaya: ${result.exceptionOrNull()?.message ?: "free AI service unavailable"}. Pehle ke ready videos safe hain."
                                        break
                                    }
                                    val (image, video) = generated
                                    val videoUri = Uri.fromFile(video)
                                    scenes = scenes.map {
                                        if (it.id == scene.id) it.copy(image = image, video = videoUri) else it
                                    }
                                    completed++
                                    status = "Scene ${sceneIndex + 1} ready. ${completed} AI videos complete."
                                }
                                exporting = false
                                val total = snapshot.count { it.text.isNotBlank() }
                                if (failedScene == 0 && completed == total) {
                                    status = "Sabhi $completed scenes ke AI videos ready hain. Ab final MP4 export kar sakte ho."
                                } else if (completed > 0 && failedScene == 0) {
                                    status = "$completed AI scene videos ready."
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting && scenes.any { it.text.isNotBlank() }
                ) { Text("Generate AI videos for all scenes (Wan 2.2)") }
                Text(
                    "Har scene ka short AI video alag generate hoga. Free GPU quota/queue ki wajah se kuch scenes fail ho sakte hain; ready scenes save rahenge. App khula rakhein.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text("Scenes (${scenes.size})", style = MaterialTheme.typography.titleLarge)
                scenes.forEachIndexed { index, scene ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = scene.text,
                                onValueChange = { value -> scenes = scenes.map { if (it.id == scene.id) it.copy(text = value) else it } },
                                label = { Text("Is scene mein kya hoga?") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                enabled = !exporting
                            )
                            Text(if (scene.image == null) "Visual: app khud scene banayega" else "Visual: tumhari selected image")
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        status = "Scene ${index + 1} ki AI image generate ho rahi hai. Free server busy ho sakta hai..."
                                        val result = withContext(Dispatchers.IO) {
                                            try {
                                                val prompt = SceneDirectorInstruction.visualText(scene.text, directorInstruction, index + 1)
                                                Result.success(FreeAiSceneImageGenerator.generate(context, prompt, index + 1))
                                            } catch (error: Exception) {
                                                Result.failure<Uri>(error)
                                            }
                                        }
                                        val generated = result.getOrNull()
                                        if (generated != null) {
                                            scenes = scenes.map { if (it.id == scene.id) it.copy(image = generated) else it }
                                            status = "Scene ${index + 1} ki AI image ready. Ab Preview scene ya MP4 export mein use hogi."
                                        } else {
                                            status = "AI image error: ${result.exceptionOrNull()?.message ?: "service unavailable"}"
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = scene.text.isNotBlank() && !exporting
                            ) { Text("Generate real AI image (free server)") }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        status = "Scene ${index + 1}: Wan 2.2 video generate ho raha hai. Free GPU queue mein waqt lag sakta hai..."
                                        val result = withContext(Dispatchers.IO) {
                                            try {
                                                val image = scene.image ?: FreeAiSceneImageGenerator.generate(
                                                    context,
                                                    SceneDirectorInstruction.visualText(scene.text, directorInstruction, index + 1),
                                                    index + 1
                                                )
                                                val prompt = SceneMotionPromptBuilder.build(scene.text, index, directorInstruction)
                                                val file = WanImageToVideoClient.generate(context, image, prompt)
                                                Result.success(Pair(image, file))
                                            } catch (error: Exception) {
                                                Result.failure<Pair<Uri, File>>(error)
                                            }
                                        }
                                        val generated = result.getOrNull()
                                        if (generated != null) {
                                            val (image, file) = generated
                                            val videoUri = Uri.fromFile(file)
                                            scenes = scenes.map { if (it.id == scene.id) it.copy(image = image, video = videoUri) else it }
                                            status = "Scene ${index + 1} ka Wan 2.2 video ready."
                                        } else {
                                            status = "Wan video error: ${result.exceptionOrNull()?.message ?: "service unavailable"}"
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = scene.text.isNotBlank() && !exporting
                            ) { Text(if (scene.video == null) "Generate real AI video (Wan 2.2)" else "Regenerate AI video (Wan 2.2)") }
                            if (scene.video != null) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(scene.video, "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(intent) }
                                            .onFailure { status = "Video player open nahi hua: ${it.message}" }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Open generated scene video") }
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        status = "Scene ${index + 1} ka preview bana raha hai..."
                                        val bitmap = withContext(Dispatchers.IO) {
                                            try {
                                                val visualText = SceneDirectorInstruction.visualText(
                                                    scene.text, directorInstruction, index + 1
                                                )
                                                val previewDir = File(context.cacheDir, "hk_scene_previews")
                                                val backgroundUri = scene.image ?: AutoSceneIllustrator.render(
                                                    context, visualText, previewDir, index
                                                )
                                                val frames = OfflineCharacterAnimator.renderPoseFrames(
                                                    context, backgroundUri, previewDir, index, style, visualText
                                                )
                                                frames

                                            } catch (_: Exception) { null }
                                        }
                                        if (bitmap != null) {
                                            val frames = bitmap as List<Uri>
                                            val firstFrame = withContext(Dispatchers.IO) {
                                                frames.firstOrNull()?.let { uri ->
                                                    BitmapFactory.decodeFile(uri.path)
                                                }
                                            }
                                            if (firstFrame != null) {
                                                previewFrames = frames
                                                previewFrameIndex = 0
                                                previewBitmap = firstFrame.asImageBitmap()
                                                previewTitle = "Scene ${index + 1} motion preview"
                                                status = "Scene ${index + 1} ke character motion frames ready hain."
                                            } else {
                                                status = "Preview frame load nahi hua."
                                            }
                                        } else {
                                            status = "Preview nahi bana. Image file ya scene text check karein."
                                        }
                                    }
                                },
                                enabled = scene.text.isNotBlank() && !exporting
                            ) { Text("Preview scene") }
                            if (scene.image != null) {
                                TextButton(
                                    onClick = { scenes = scenes.map { if (it.id == scene.id) it.copy(image = null) else it } },
                                    enabled = !exporting
                                ) { Text("Remove image") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { pickingForId = scene.id; imagePicker.launch(arrayOf("image/*")) }, enabled = !exporting) { Text("Optional image") }
                                OutlinedButton(onClick = { if (scene.text.isNotBlank()) speak(scene.text) }, enabled = scene.text.isNotBlank() && !exporting) { Text("Play voice") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (index > 0) {
                                            val updated = scenes.toMutableList()
                                            val item = updated.removeAt(index)
                                            updated.add(index - 1, item)
                                            scenes = updated
                                        }
                                    },
                                    enabled = index > 0 && !exporting
                                ) { Text("Move up") }
                                OutlinedButton(
                                    onClick = {
                                        if (index < scenes.lastIndex) {
                                            val updated = scenes.toMutableList()
                                            val item = updated.removeAt(index)
                                            updated.add(index + 1, item)
                                            scenes = updated
                                        }
                                    },
                                    enabled = index < scenes.lastIndex && !exporting
                                ) { Text("Move down") }
                                OutlinedButton(
                                    onClick = {
                                        scenes = scenes.toMutableList().also {
                                            it.add(index + 1, scene.copy(id = nextId))
                                        }
                                        nextId += 1
                                    },
                                    enabled = !exporting
                                ) { Text("Duplicate") }
                            }
                            if (scenes.size > 1) {
                                TextButton(onClick = { scenes = scenes.filterNot { it.id == scene.id } }, enabled = !exporting) { Text("Remove scene") }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val source = (if (storyDraft.isNotBlank()) storyDraft else scenes.joinToString(" ") { it.text }).trim()
                        val parts = StoryScenePlanner.split(source)
                        if (parts.isEmpty()) status = "Pehle poori story likho."
                        else {
                            scenes = parts.mapIndexed { index, part -> StoryScene(index + 1, part) }
                            nextId = parts.size + 1
                            status = "${parts.size} scenes ban gaye. Har scene alag process hoga."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("Auto split into scenes") }
                OutlinedButton(
                    onClick = { scenes = scenes + StoryScene(nextId, ""); nextId += 1 },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("+ Add scene") }
                Button(
                    onClick = { speakFullStory() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = scenes.any { it.text.isNotBlank() } && !exporting
                ) { Text("Play full story voice") }
                OutlinedButton(
                    onClick = {
                        tts?.stop()
                        status = "Voice playback stop kar diya."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = voiceReady && !exporting
                ) { Text("Stop voice playback") }
                Button(onClick = { exportStory() }, modifier = Modifier.fillMaxWidth(), enabled = !exporting) {
                    Text(if (exporting) "Exporting..." else "Create one MP4 video")
                }
                if (exporting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        "Export chal raha hai. App ko band na karein; scene aur voice processing poori hone dein.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (previewBitmap != null) {
                    Dialog(onDismissRequest = {
                        previewBitmap = null
                        previewFrames = emptyList()
                        previewFrameIndex = 0
                    }) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(previewTitle, style = MaterialTheme.typography.titleMedium)
                                Image(
                                    bitmap = previewBitmap!!,
                                    contentDescription = previewTitle,
                                    modifier = Modifier.fillMaxWidth().height(210.dp),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    "Automatic motion preview • ${previewFrames.size} frames",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = {
                                        previewBitmap = null
                                        previewFrames = emptyList()
                                        previewFrameIndex = 0
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Close preview") }
                            }
                        }
                    }
                }
                Text(status, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Voiceover phone ke installed Android TTS se locally banta hai. Image na dene par app story ke lafzon se scene-wise illustrated backgrounds khud banata hai aur har scene ko uske voiceover duration ke saath dikhata hai. Ye free offline 2D illustration + motion hai; cinematic AI 3D video nahi.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}