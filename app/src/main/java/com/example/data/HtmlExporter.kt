package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Generates a complete, self-contained, single-file HTML5 3-life quiz arena
 * and classroom student wheel using the user's quiz JSON and student roster.
 */
object HtmlExporter {

    fun generateStandaloneHtml(
        quiz: QuizDocument,
        students: List<Student>,
    ): String {
        val quizJson = JSONObject().apply {
            put("title", quiz.title)
            put("category", quiz.category)
            put("difficulty", quiz.difficulty)
            put("timePerQuestion", quiz.timePerQuestion)
            put("questions", JSONArray().apply {
                quiz.questions.forEachIndexed { idx, q ->
                    put(
                        JSONObject().apply {
                            put("id", idx + 1)
                            put("question", q.question)
                            put("options", JSONArray(q.options))
                            put("correctIndex", q.correctIndex)
                            put("explanation", q.explanation)
                        }
                    )
                }
            })
        }.toString()

        val studentNames = JSONArray(
            students.map { it.name }.ifEmpty { listOf("Elif", "Mert", "Zeynep", "Kerem", "Defne", "Yusuf") }
        ).toString()

        val safeTitle = escapeHtml(quiz.title)
        val safeQuizJson = quizJson.replace("</script", "<\\/script")
        val safeStudentsJson = studentNames.replace("</script", "<\\/script")

        return """<!DOCTYPE html>
<html lang="tr">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />
<title>$safeTitle — Bilgi Arenası HTML</title>
<style>
  :root{--bg:#0d1120;--surface:#151b30;--card:#1d2542;--border:#2e3a63;--text:#f3f6ff;--muted:#9aa8c7;--cyan:#38bdf8;--amber:#ffb703;--coral:#ff4d6d;--mint:#06d6a0;}
  *{box-sizing:border-box;margin:0;padding:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif}
  body{background:radial-gradient(circle at top,#1a2346,#0d1120 65%);color:var(--text);min-height:100vh;padding:max(16px,env(safe-area-inset-top)) max(16px,env(safe-area-inset-right)) max(16px,env(safe-area-inset-bottom)) max(16px,env(safe-area-inset-left))}
  .wrap{max-width:760px;margin:0 auto}
  .header{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:12px;margin-bottom:16px;padding:16px;background:var(--surface);border:1px solid var(--border);border-radius:20px}
  .brand{font-size:20px;font-weight:800;color:var(--cyan)}
  .sub{font-size:12px;color:var(--muted)}
  .tabs{display:flex;gap:8px}
  button{cursor:pointer;border:none;border-radius:12px;font-weight:700;padding:10px 14px;transition:.15s transform,.15s opacity}
  button:active{transform:scale(.97)}
  .tab{background:var(--card);color:var(--muted);border:1px solid var(--border)}
  .tab.active{background:var(--cyan);color:#042032;border-color:var(--cyan)}
  .card{background:var(--surface);border:1px solid var(--border);border-radius:22px;padding:20px;margin-bottom:16px}
  .hud{display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:16px}
  .hearts{font-size:22px;letter-spacing:4px}
  .pill{background:var(--card);border:1px solid var(--border);padding:6px 12px;border-radius:999px;font-size:13px;font-weight:700}
  .pill.gold{color:var(--amber)} .pill.time{color:var(--cyan)} .pill.time.low{color:var(--coral)}
  .qtext{font-size:20px;font-weight:700;line-height:1.4;margin-bottom:18px}
  .opts{display:grid;gap:10px}
  .opt{width:100%;text-align:left;background:var(--card);color:var(--text);border:1px solid var(--border);padding:14px 16px;border-radius:14px;font-size:15px;display:flex;gap:10px;align-items:center}
  .opt .tag{width:28px;height:28px;border-radius:8px;background:#263055;display:inline-flex;align-items:center;justify-content:center;color:var(--cyan);font-weight:800;flex-shrink:0}
  .opt.correct{background:#063428;border-color:var(--mint);color:#a7f3d0}
  .opt.wrong{background:#3f1220;border-color:var(--coral);color:#fecdd3}
  .opt:disabled{opacity:.65;cursor:default}
  .jokers{display:flex;gap:8px;flex-wrap:wrap;margin-top:16px}
  .joker{flex:1;min-width:110px;background:var(--card);border:1px solid var(--border);color:var(--amber);font-size:13px}
  .joker:disabled{opacity:.35}
  .primary{background:var(--cyan);color:#042032;width:100%;padding:14px;font-size:16px;margin-top:14px}
  .explain{margin-top:14px;padding:14px;border-radius:14px;background:var(--card);border-left:4px solid var(--mint);font-size:14px;line-height:1.5}
  .explain.bad{border-left-color:var(--coral)}
  .hide{display:none}
  .wheel-box{display:flex;flex-direction:column;align-items:center;gap:14px}
  canvas{max-width:100%;height:auto}
  .winner{font-size:24px;font-weight:800;color:var(--amber);text-align:center}
  textarea{width:100%;min-height:160px;background:#0a0d1a;color:#a7f3d0;border:1px solid var(--border);border-radius:14px;padding:12px;font-family:monospace;font-size:12px;margin-top:8px}
  .progress{height:6px;background:var(--card);border-radius:999px;overflow:hidden;margin-bottom:14px}
  .bar{height:100%;background:linear-gradient(90deg,var(--cyan),var(--mint));transition:width .3s}
  .center{text-align:center}
  .big-score{font-size:48px;font-weight:900;color:var(--amber);margin:10px 0}
</style>
</head>
<body>
<div class="wrap">
  <div class="header">
    <div>
      <div class="brand">⚡ Bilgi Arenası</div>
      <div class="sub" id="quizMeta">$safeTitle</div>
    </div>
    <div class="tabs">
      <button class="tab active" onclick="showTab('game',this)">3 Can Yarışma</button>
      <button class="tab" onclick="showTab('wheel',this)">Çark</button>
      <button class="tab" onclick="showTab('json',this)">JSON</button>
    </div>
  </div>

  <div id="tab-game" class="card">
    <div id="startView" class="center">
      <h2 style="margin-bottom:8px" id="startTitle">$safeTitle</h2>
      <p class="sub" style="margin-bottom:16px" id="activePlayerLbl">3 Can • Kombo Çarpanı</p>
      <button class="primary" onclick="startGame()">Yarışmayı Başlat ▶</button>
    </div>
    <div id="playView" class="hide">
      <div class="progress"><div class="bar" id="progBar"></div></div>
      <div class="hud">
        <div class="hearts" id="hearts">❤️❤️❤️</div>
        <div class="pill gold">Puan: <span id="score">0</span> • Seri x<span id="streak">1</span></div>
        <div class="pill time" id="timerPill">⏱ <span id="timer">20</span>s</div>
      </div>
      <div class="sub" id="qCounter" style="margin-bottom:6px"></div>
      <div class="qtext" id="qText"></div>
      <div class="opts" id="optsBox"></div>
      <div id="explainBox" class="explain hide"></div>
      <div class="jokers">
        <button class="joker" id="j50" onclick="use5050()">%50 Eleme</button>
        <button class="joker" id="jTime" onclick="useExtraTime()">+15 Saniye</button>
        <button class="joker" id="jSkip" onclick="useSkip()">Pas Geç</button>
      </div>
      <button class="primary hide" id="nextBtn" onclick="nextQuestion()">Sonraki Soru →</button>
    </div>
    <div id="endView" class="hide center">
      <h2 id="endTitle">Yarışma Tamamlandı!</h2>
      <div class="big-score" id="finalScore">0</div>
      <p class="sub" id="endStats" style="margin-bottom:16px"></p>
      <button class="primary" onclick="startGame()">Tekrar Oyna ↻</button>
    </div>
  </div>

  <div id="tab-wheel" class="card hide">
    <div class="wheel-box">
      <canvas id="wheelCanvas" width="320" height="320"></canvas>
      <div class="winner" id="winnerText">Çarkı çevir ve öğrenciyi seç!</div>
      <button class="primary" onclick="spinWheel()">Çarkı Çevir 🎡</button>
    </div>
  </div>

  <div id="tab-json" class="card hide">
    <h3>JSON Test Yükleyici</h3>
    <p class="sub">Gemini'den aldığınız JSON testini buraya yapıştırıp hemen çalıştırabilirsiniz.</p>
    <textarea id="jsonInput"></textarea>
    <button class="primary" onclick="loadCustomJson()">JSON Testini Yükle & Çalıştır</button>
    <p class="sub" id="jsonStatus" style="margin-top:8px"></p>
  </div>
</div>

<script>
let quiz = $safeQuizJson;
let students = $safeStudentsJson;
let activePlayer = "";
let idx=0, lives=3, score=0, streak=0, correctCount=0, timeLeft=20, timerId=null, answered=false;
let used50=false, usedTime=false, usedSkip=false;
const letters=['A','B','C','D','E','F'];
document.getElementById('jsonInput').value = JSON.stringify(quiz, null, 2);

function showTab(name, btn){
  ['game','wheel','json'].forEach(t=>document.getElementById('tab-'+t).classList.toggle('hide',t!==name));
  document.querySelectorAll('.tab').forEach(b=>b.classList.remove('active'));
  btn.classList.add('active');
  if(name==='wheel') drawWheel(wheelAngle);
}

function startGame(){
  idx=0; lives=3; score=0; streak=0; correctCount=0;
  used50=false; usedTime=false; usedSkip=false;
  document.getElementById('j50').disabled=false;
  document.getElementById('jTime').disabled=false;
  document.getElementById('jSkip').disabled=false;
  document.getElementById('startView').classList.add('hide');
  document.getElementById('endView').classList.add('hide');
  document.getElementById('playView').classList.remove('hide');
  renderQuestion();
}

function renderQuestion(){
  clearInterval(timerId);
  answered=false;
  const q = quiz.questions[idx];
  document.getElementById('qCounter').textContent = activePlayer + " • Soru " + (idx+1) + " / " + quiz.questions.length;
  document.getElementById('progBar').style.width = ((idx)/quiz.questions.length*100) + "%";
  document.getElementById('hearts').textContent = "❤️".repeat(lives) + "🖤".repeat(3-lives);
  document.getElementById('score').textContent = score;
  document.getElementById('streak').textContent = Math.max(1, Math.min(streak+1, 4));
  document.getElementById('qText').textContent = q.question;
  document.getElementById('explainBox').classList.add('hide');
  document.getElementById('nextBtn').classList.add('hide');
  const box = document.getElementById('optsBox'); box.innerHTML='';
  q.options.forEach((opt, i)=>{
    const b=document.createElement('button'); b.className='opt'; b.dataset.idx=i;
    b.innerHTML = '<span class="tag">'+letters[i]+'</span><span>'+opt.replace(/</g,'&lt;')+'</span>';
    b.onclick = ()=>answer(i);
    box.appendChild(b);
  });
  timeLeft = quiz.timePerQuestion || 20;
  updateTimerUi();
  timerId = setInterval(()=>{
    timeLeft--; updateTimerUi();
    if(timeLeft<=0){ clearInterval(timerId); answer(-1); }
  },1000);
}

function updateTimerUi(){
  document.getElementById('timer').textContent = timeLeft;
  document.getElementById('timerPill').classList.toggle('low', timeLeft<=5);
}

function answer(choice){
  if(answered) return;
  answered=true; clearInterval(timerId);
  const q = quiz.questions[idx];
  const btns = document.querySelectorAll('#optsBox .opt');
  btns.forEach(b=>{
    b.disabled=true;
    const bi=Number(b.dataset.idx);
    if(bi===q.correctIndex) b.classList.add('correct');
    else if(bi===choice) b.classList.add('wrong');
  });
  const exp=document.getElementById('explainBox');
  if(choice===q.correctIndex){
    streak++; correctCount++;
    const mult = Math.min(streak, 4);
    const gain = (100 + timeLeft*5) * mult;
    score += gain;
    exp.className='explain';
    exp.textContent = "✅ Harika! +" + gain + " puan. " + (q.explanation||'');
  } else {
    lives--; streak=0;
    exp.className='explain bad';
    exp.textContent = (choice===-1 ? "⏰ Süre doldu! " : "❌ Yanlış cevap! ") + (q.explanation||'');
  }
  document.getElementById('hearts').textContent = "❤️".repeat(Math.max(0,lives)) + "🖤".repeat(Math.max(0,3-lives));
  document.getElementById('score').textContent = score;
  exp.classList.remove('hide');
  const nb=document.getElementById('nextBtn');
  nb.textContent = (lives<=0 || idx>=quiz.questions.length-1) ? "Sonuçları Gör 🏆" : "Sonraki Soru →";
  nb.classList.remove('hide');
}

function nextQuestion(){
  if(lives<=0 || idx>=quiz.questions.length-1){
    document.getElementById('playView').classList.add('hide');
    document.getElementById('endView').classList.remove('hide');
    document.getElementById('endTitle').textContent = lives>0 ? "🏆 Tebrikler! Test Tamamlandı" : "💔 3 Can Tükendi";
    document.getElementById('finalScore').textContent = score;
    document.getElementById('endStats').textContent = activePlayer + " • Doğru: " + correctCount + "/" + quiz.questions.length + " • Kalan Can: " + lives;
  } else { idx++; renderQuestion(); }
}

function use5050(){
  if(used50||answered) return; used50=true; document.getElementById('j50').disabled=true;
  const q=quiz.questions[idx];
  const wrongs=[...document.querySelectorAll('#optsBox .opt')].filter(b=>Number(b.dataset.idx)!==q.correctIndex);
  wrongs.sort(()=>Math.random()-.5).slice(0,2).forEach(b=>{b.disabled=true;b.style.opacity='.25';});
}
function useExtraTime(){
  if(usedTime||answered) return; usedTime=true; document.getElementById('jTime').disabled=true;
  timeLeft+=15; updateTimerUi();
}
function useSkip(){
  if(usedSkip||answered) return; usedSkip=true; document.getElementById('jSkip').disabled=true;
  clearInterval(timerId); answered=true; nextQuestion();
}

function loadCustomJson(){
  const s=document.getElementById('jsonStatus');
  try{
    const parsed=JSON.parse(document.getElementById('jsonInput').value.trim());
    if(!Array.isArray(parsed.questions)||!parsed.questions.length) throw new Error("questions dizisi boş!");
    quiz=parsed;
    document.getElementById('quizMeta').textContent=quiz.title||'Özel Test';
    document.getElementById('startTitle').textContent=quiz.title||'Özel Test';
    s.textContent="✅ Yüklendi! ("+quiz.questions.length+" soru)";
    showTab('game', document.querySelectorAll('.tab')[0]);
    startGame();
  }catch(e){ s.textContent="❌ Hata: "+e.message; }
}

let wheelAngle=0, spinning=false;
const sliceColors=['#38bdf8','#ff4d6d','#ffb703','#06d6a0','#a78bfa','#fb7185','#2dd4bf','#f97316'];
function drawWheel(angle){
  const c=document.getElementById('wheelCanvas'), ctx=c.getContext('2d');
  const cx=c.width/2, cy=c.height/2, r=140, n=students.length, step=2*Math.PI/n;
  ctx.clearRect(0,0,c.width,c.height);
  for(let i=0;i<n;i++){
    const a0=angle+i*step, a1=a0+step;
    ctx.beginPath(); ctx.moveTo(cx,cy); ctx.arc(cx,cy,r,a0,a1); ctx.closePath();
    ctx.fillStyle=sliceColors[i%sliceColors.length]; ctx.fill();
    ctx.save(); ctx.translate(cx,cy); ctx.rotate(a0+step/2);
    ctx.fillStyle='#0d1120'; ctx.font='bold 14px system-ui'; ctx.textAlign='right';
    ctx.fillText(students[i].slice(0,14), r-14, 5); ctx.restore();
  }
  ctx.beginPath(); ctx.arc(cx,cy,22,0,2*Math.PI); ctx.fillStyle='#0d1120'; ctx.fill();
  ctx.beginPath(); ctx.moveTo(cx,14); ctx.lineTo(cx-12,0); ctx.lineTo(cx+12,0); ctx.closePath(); ctx.fillStyle='#ffb703'; ctx.fill();
}
function spinWheel(){
  if(spinning) return; spinning=true;
  const target=wheelAngle + Math.PI*10 + Math.random()*Math.PI*2;
  const start=wheelAngle, dur=3200, t0=performance.now();
  function frame(now){
    const p=Math.min((now-t0)/dur,1), ease=1-Math.pow(1-p,3);
    wheelAngle=start+(target-start)*ease; drawWheel(wheelAngle);
    if(p<1) requestAnimationFrame(frame);
    else {
      spinning=false;
      const n=students.length, step=2*Math.PI/n;
      const norm=((-Math.PI/2 - wheelAngle)%(2*Math.PI)+2*Math.PI)%(2*Math.PI);
      const wi=Math.floor(norm/step)%n;
      activePlayer=students[wi];
      document.getElementById('winnerText').textContent="🎉 Seçilen: "+activePlayer;
      document.getElementById('activePlayerLbl').textContent=activePlayer+" • 3 Can • Kombo Çarpanı";
    }
  }
  requestAnimationFrame(frame);
}
drawWheel(0);
</script>
</body>
</html>"""
    }

    fun shareHtmlFile(context: Context, quiz: QuizDocument, students: List<Student>): Result<Unit> {
        return try {
            val html = generateStandaloneHtml(quiz, students)
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val slug = quiz.title
                .lowercase()
                .replace(Regex("[^a-z0-9çğıöşü]+"), "_")
                .trim('_')
                .ifEmpty { "bilgi_arenasi_test" }
                .take(40)
            val outFile = File(exportsDir, "$slug.html")
            outFile.writeText(html, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${quiz.title} — Bilgi Arenası HTML Testi")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "HTML Testini Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
