import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';

const require = createRequire('C:\\Users\\2005b\\.gemini\\antigravity-cli\\brain\\62cca827-fb17-4e99-8217-d0e8f0d005a4\\scratch\\pw-runner\\package.json');
const { chromium } = require('playwright');

const OUT_DIR = 'D:\\EduQuiz AI\\docs\\report\\assets';
fs.mkdirSync(OUT_DIR, { recursive: true });

function wrapShell(title, subtitle, bodyHtml, legendItems, width = 960) {
  const legendHtml = legendItems.map(([color, border, label]) => `
    <span class="legend-item">
      <span class="legend-swatch" style="background:${color};border-color:${border};"></span>
      <span>${label}</span>
    </span>
  `).join('');

  return `<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    width: ${width}px;
    background: #FFFFFF;
    font-family: "Segoe UI", "Roboto", "Arial", sans-serif;
    color: #0F172A;
    padding: 18px 20px 16px 20px;
  }
  .diagram-frame {
    border: 1.5px solid #CBD5E1;
    border-radius: 10px;
    background: #FFFFFF;
    overflow: hidden;
  }
  .diagram-header {
    background: linear-gradient(90deg, #F8FAFC 0%, #F1F5F9 100%);
    border-bottom: 1.5px solid #CBD5E1;
    padding: 12px 18px;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  .diagram-title { font-size: 16px; font-weight: 700; color: #0F172A; letter-spacing: -0.2px; }
  .diagram-sub { font-size: 12px; color: #475569; margin-top: 2px; }
  .diagram-tag {
    font-size: 11px; font-weight: 700; color: #1E40AF;
    background: #DBEAFE; border: 1px solid #93C5FD;
    padding: 3px 10px; border-radius: 999px; white-space: nowrap;
  }
  .diagram-body { padding: 16px 18px; background: #FFFFFF; }
  .legend-box {
    border-top: 1.5px dashed #CBD5E1;
    background: #F8FAFC;
    padding: 9px 16px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 14px;
    font-size: 11.5px;
    color: #334155;
  }
  .legend-title { font-weight: 700; color: #0F172A; text-transform: uppercase; font-size: 11px; letter-spacing: 0.4px; }
  .legend-item { display: inline-flex; align-items: center; gap: 6px; }
  .legend-swatch { width: 13px; height: 13px; border-radius: 3px; border: 1.5px solid; display: inline-block; }
  .code { font-family: "Consolas", "Courier New", monospace; font-size: 11px; background: rgba(15,23,42,0.06); padding: 1px 4px; border-radius: 3px; }
  .box { border: 1.5px solid #94A3B8; border-radius: 8px; padding: 10px 12px; background: #F8FAFC; }
  .box-blue { background: #EFF6FF; border-color: #3B82F6; }
  .box-green { background: #F0FDF4; border-color: #22C55E; }
  .box-amber { background: #FFFBEB; border-color: #F59E0B; }
  .box-purple { background: #F5F3FF; border-color: #8B5CF6; }
  .box-red { background: #FEF2F2; border-color: #EF4444; }
  .box-slate { background: #F8FAFC; border-color: #64748B; }
  .box-title { font-weight: 700; font-size: 13px; margin-bottom: 5px; color: #0F172A; }
  .pill { display: inline-block; font-size: 10.5px; font-weight: 700; padding: 2px 7px; border-radius: 999px; border: 1px solid; }
  .pill-blue { background: #DBEAFE; color: #1E40AF; border-color: #93C5FD; }
  .pill-green { background: #DCFCE7; color: #166534; border-color: #86EFAC; }
  .pill-amber { background: #FEF3C7; color: #92400E; border-color: #FCD34D; }
  .pill-red { background: #FEE2E2; color: #991B1B; border-color: #FCA5A5; }
  .pill-purple { background: #EDE9FE; color: #5B21B6; border-color: #C4B5FD; }
  ul.compact { padding-left: 16px; font-size: 11.8px; line-height: 1.48; color: #1E293B; }
  ul.compact li { margin-bottom: 2px; }
  .arrow-down { text-align: center; font-size: 18px; font-weight: 700; color: #475569; line-height: 1; margin: 5px 0; }
</style>
</head>
<body>
  <div class="diagram-frame">
    <div class="diagram-header">
      <div>
        <div class="diagram-title">${title}</div>
        <div class="diagram-sub">${subtitle}</div>
      </div>
      <div class="diagram-tag">EduQuiz AI &bull; Architecture</div>
    </div>
    <div class="diagram-body">${bodyHtml}</div>
    <div class="legend-box">
      <span class="legend-title">Chú giải:</span>
      ${legendHtml}
    </div>
  </div>
</body>
</html>`;
}

const diagrams = [
  {
    file: 'fig_2_1_usecase_overview.png',
    width: 980,
    html: () => wrapShell(
      'Sơ đồ Tổng quan Tác nhân & Phân hệ Nghiệp vụ EduQuiz AI',
      'Phân tách 4 tác nhân chính tương tác qua 5 phân hệ chức năng cốt lõi (RBAC + AI Pipeline)',
      `
      <div style="display:grid; grid-template-columns: 230px 1fr 220px; gap: 16px; align-items: stretch;">
        <div style="display:flex; flex-direction:column; gap:10px; justify-content:space-between;">
          <div class="box box-red">
            <div class="box-title">1. Quản trị viên (ROLE_ADMIN)</div>
            <ul class="compact">
              <li>Quản lý user, khóa/mở (<span class="code">LOCKED</span>), import CSV</li>
              <li>Giám sát toàn bộ kỳ thi &amp; đóng khẩn cấp</li>
              <li>Cấu hình AI động (<span class="code">/admin/settings</span>)</li>
            </ul>
          </div>
          <div class="box box-blue">
            <div class="box-title">2. Giảng viên (ROLE_TEACHER)</div>
            <ul class="compact">
              <li>Quản lý Môn học &amp; Chương mục</li>
              <li>Ngân hàng câu hỏi + Kho dùng chung (<span class="code">V8</span>)</li>
              <li>Số hóa PDF AI &amp; Duyệt Human-in-the-loop</li>
              <li>Ma trận/Đa mã đề (<span class="code">V7</span>), Giám sát live &amp; Thống kê</li>
            </ul>
          </div>
          <div class="box box-green">
            <div class="box-title">3. Sinh viên (ROLE_STUDENT)</div>
            <ul class="compact">
              <li>Thi trực tuyến (Auto-save, Đếm ngược Server)</li>
              <li>Xem kết quả, giải thích &amp; Luyện điểm yếu AI</li>
              <li>Sổ tay câu sai, Flashcard, Bản đồ năng lực</li>
              <li>Tự tạo đề luyện tập (<span class="code">V9</span>)</li>
            </ul>
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:9px; justify-content:center; border:1.5px dashed #94A3B8; border-radius:10px; padding:12px; background:#F8FAFC;">
          <div style="text-align:center; font-weight:700; font-size:12.5px; color:#334155; margin-bottom:2px;">HỆ THỐNG EDUQUIZ AI (SPRING BOOT 3.3.5 + SPRING SECURITY 6)</div>
          <div class="box box-red" style="padding:8px 11px;">
            <div class="box-title" style="font-size:12.5px;">Phân hệ 1: Xác thực, RBAC &amp; Cấu hình AI động</div>
            <div style="font-size:11.5px; color:#334155;">BCrypt, kiểm tra <span class="code">UserStatus</span>, khóa <span class="code">/h2-console</span>, mã hóa API Key <span class="code">AES-256-GCM</span>.</div>
          </div>
          <div class="box box-blue" style="padding:8px 11px;">
            <div class="box-title" style="font-size:12.5px;">Phân hệ 2: Môn học, Chương &amp; Ngân hàng Câu hỏi (<span class="code">V2, V8</span>)</div>
            <div style="font-size:11.5px; color:#334155;">Kho cá nhân / Kho chia sẻ (<span class="code">is_shared</span>), Clone về kho riêng, Khóa sửa câu đã thi.</div>
          </div>
          <div class="box box-amber" style="padding:8px 11px;">
            <div class="box-title" style="font-size:12.5px;">Phân hệ 3: Pipeline Số hóa PDF &amp; Trợ lý AI Đa Provider</div>
            <div style="font-size:11.5px; color:#334155;">Apache PDFBox (tối đa 40 trang) &rarr; Chunking &rarr; JSON Repair &rarr; Preview duyệt trước khi lưu.</div>
          </div>
          <div class="box box-green" style="padding:8px 11px;">
            <div class="box-title" style="font-size:12.5px;">Phân hệ 4: Tổ chức Thi, Đa mã đề &amp; Giám sát Live (<span class="code">V3, V5–V7</span>)</div>
            <div style="font-size:11.5px; color:#334155;">Mã đề <span class="code">101..110</span>, đảo đáp án theo seed, Auto-save, Live Proctoring 5s, Thu bài cưỡng bức, chặn AI <span class="code">403</span>.</div>
          </div>
          <div class="box box-purple" style="padding:8px 11px;">
            <div class="box-title" style="font-size:12.5px;">Phân hệ 5: Thống kê Chương/Độ khó &amp; Tự luyện tập (<span class="code">V9</span>)</div>
            <div style="font-size:11.5px; color:#334155;">Batch Fetch khử <span class="code">N+1</span>, Chart.js 4 biểu đồ, CSV UTF-8 BOM, <span class="code">practice_sessions</span> cô lập đề thi.</div>
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:12px; justify-content:center;">
          <div class="box box-amber">
            <div class="box-title">4. AI Providers (Ngoài)</div>
            <ul class="compact">
              <li><strong>Google Gemini:</strong> <span class="code">gemini-2.5-flash</span> (fallback 503 <span class="code">flash-lite</span>)</li>
              <li><strong>Groq Cloud:</strong> OpenAI-compatible</li>
              <li><strong>OpenRouter:</strong> Đa model mở</li>
              <li><strong>Ollama Local:</strong> <span class="code">qwen2.5:3b</span> offline</li>
            </ul>
          </div>
          <div class="box box-slate">
            <div class="box-title">Lưu trữ &amp; Bảo toàn</div>
            <ul class="compact">
              <li>MySQL 8.0 / H2 (<span class="code">17</span> bảng)</li>
              <li>Snapshot Audit trên <span class="code">attempt_answers</span></li>
              <li>Migration <span class="code">V2–V9</span> + Rollback</li>
            </ul>
          </div>
        </div>
      </div>`,
      [
        ['#FEE2E2', '#EF4444', 'Quản trị hệ thống (ADMIN)'],
        ['#EFF6FF', '#3B82F6', 'Nghiệp vụ Giảng viên (TEACHER)'],
        ['#F0FDF4', '#22C55E', 'Nghiệp vụ Sinh viên (STUDENT)'],
        ['#FFFBEB', '#F59E0B', 'Dịch vụ AI & PDF Pipeline'],
        ['#F5F3FF', '#8B5CF6', 'Phân tích năng lực & Tự luyện (V9)']
      ]
    )
  },

  {
    file: 'fig_2_2_pdf_ai_sequence.png',
    width: 980,
    html: () => wrapShell(
      'Sơ đồ Tuần tự Luồng Số hóa Câu hỏi từ PDF theo Mô hình Human-in-the-loop',
      'Xử lý khép kín từ Upload PDF -> Apache PDFBox -> Chunking/JSON Repair -> Giảng viên duyệt -> Lưu DB',
      `
      <svg viewBox="0 0 940 485" width="100%" style="display:block;font-family:'Segoe UI',Arial,sans-serif;">
        <defs>
          <marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse">
            <path d="M 0 1 L 10 5 L 0 9 z" fill="#1E293B"/>
          </marker>
          <marker id="arr-dash" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse">
            <path d="M 0 1 L 10 5 L 0 9 z" fill="#2563EB"/>
          </marker>
        </defs>
        <!-- Lifelines -->
        ${[
          [86, 'Giảng viên (UI)', '#DBEAFE', '#2563EB', 148],
          [272, 'AiGenerationRestController', '#EDE9FE', '#7C3AED', 180],
          [468, 'PdfExtractorServiceImpl', '#DCFCE7', '#16A34A', 166],
          [664, 'GeminiAiServiceImpl + LLM', '#FEF3C7', '#D97706', 180],
          [852, 'AiQuestionBankService + DB', '#FEE2E2', '#DC2626', 172],
        ].map(([x, label, bg, bd, w]) => `
          <rect x="${x-(w/2)}" y="8" width="${w}" height="36" rx="6" fill="${bg}" stroke="${bd}" stroke-width="1.5"/>
          <text x="${x}" y="30" text-anchor="middle" font-size="11" font-weight="700" fill="#0F172A">${label}</text>
          <line x1="${x}" y1="44" x2="${x}" y2="466" stroke="#94A3B8" stroke-width="1.5" stroke-dasharray="5,4"/>
        `).join('')}

        <!-- Step 1 -->
        <line x1="86" y1="74" x2="269" y2="74" stroke="#1E293B" stroke-width="1.7" marker-end="url(#arr)"/>
        <text x="178" y="66" text-anchor="middle" font-size="10.5" font-weight="600" fill="#0F172A">1. POST /api/teacher/ai/generate (PDF, trang, số câu)</text>

        <!-- Step 2 -->
        <line x1="272" y1="112" x2="465" y2="112" stroke="#1E293B" stroke-width="1.7" marker-end="url(#arr)"/>
        <text x="370" y="104" text-anchor="middle" font-size="10.5" font-weight="600" fill="#0F172A">2. extractText(file, startPage, endPage)</text>
        <rect x="386" y="120" width="164" height="38" rx="4" fill="#F0FDF4" stroke="#86EFAC"/>
        <text x="468" y="135" text-anchor="middle" font-size="10" fill="#166534">PDFBox 2.0.31: tối đa 40 trang,</text>
        <text x="468" y="149" text-anchor="middle" font-size="10" fill="#166534">chặn PDF mã hóa &amp; PDF scan</text>

        <!-- Step 3 -->
        <line x1="468" y1="178" x2="275" y2="178" stroke="#2563EB" stroke-width="1.5" stroke-dasharray="4,3" marker-end="url(#arr-dash)"/>
        <text x="370" y="170" text-anchor="middle" font-size="10.5" fill="#1D4ED8">3. Chuỗi văn bản sạch (cleanText)</text>

        <!-- Step 4 -->
        <line x1="272" y1="210" x2="661" y2="210" stroke="#1E293B" stroke-width="1.7" marker-end="url(#arr)"/>
        <text x="466" y="202" text-anchor="middle" font-size="10.5" font-weight="600" fill="#0F172A">4. generateQuestions(text, numQuestions, difficulty, type)</text>
        <rect x="572" y="218" width="184" height="52" rx="4" fill="#FFFBEB" stroke="#FCD34D"/>
        <text x="664" y="232" text-anchor="middle" font-size="10" fill="#92400E">Chia chunk (6k Ollama / 12k Cloud)</text>
        <text x="664" y="246" text-anchor="middle" font-size="10" fill="#92400E">RestClient.exchange() UTF-8 + retry 1 lần</text>
        <text x="664" y="260" text-anchor="middle" font-size="10" fill="#92400E">repairJsonArray() + backfill + dedup</text>

        <!-- Step 5 -->
        <line x1="664" y1="290" x2="89" y2="290" stroke="#2563EB" stroke-width="1.6" stroke-dasharray="4,3" marker-end="url(#arr-dash)"/>
        <text x="375" y="283" text-anchor="middle" font-size="11" font-weight="700" fill="#1D4ED8">5. Trả List&lt;AiQuestionPreviewDTO&gt; (CHƯA lưu DB)</text>

        <!-- Human-in-the-loop box -->
        <rect x="12" y="302" width="148" height="44" rx="5" fill="#EFF6FF" stroke="#3B82F6" stroke-width="1.5"/>
        <text x="86" y="319" text-anchor="middle" font-size="10.5" font-weight="700" fill="#1E40AF">Human-in-the-loop</text>
        <text x="86" y="334" text-anchor="middle" font-size="10" fill="#1E3A8A">Sửa nội dung, đáp án, tick chọn</text>

        <!-- Step 6 -->
        <line x1="86" y1="368" x2="269" y2="368" stroke="#1E293B" stroke-width="1.7" marker-end="url(#arr)"/>
        <text x="178" y="360" text-anchor="middle" font-size="10.5" font-weight="600" fill="#0F172A">6. POST /api/teacher/ai/save</text>

        <!-- Step 7 -->
        <line x1="272" y1="402" x2="849" y2="402" stroke="#1E293B" stroke-width="1.7" marker-end="url(#arr)"/>
        <text x="560" y="394" text-anchor="middle" font-size="10.5" font-weight="600" fill="#0F172A">7. saveAiGeneratedQuestions(request, teacherId): kiểm IDOR Subject/Chapter &amp; Validate</text>

        <!-- Step 8 -->
        <line x1="852" y1="440" x2="89" y2="440" stroke="#2563EB" stroke-width="1.6" stroke-dasharray="4,3" marker-end="url(#arr-dash)"/>
        <text x="468" y="432" text-anchor="middle" font-size="11" font-weight="700" fill="#166534">8. Lưu questions (is_ai_generated=true) &amp; question_options &rarr; Trả savedCount</text>
      </svg>`,
      [
        ['#EFF6FF', '#2563EB', 'Giao diện Giảng viên & Kiểm duyệt'],
        ['#F0FDF4', '#16A34A', 'Apache PDFBox 2.0.31 Trích xuất PDF'],
        ['#FFFBEB', '#D97706', 'Điều phối AI Chunking & JSON Repair'],
        ['#FEE2E2', '#DC2626', 'Lưu bền vững có kiểm tra IDOR']
      ]
    )
  },

  {
    file: 'fig_2_3_exam_lifecycle.png',
    width: 980,
    html: () => wrapShell(
      'Vòng đời Đề thi (DRAFT -> PUBLISHED -> CLOSED) & Luồng Phòng thi Trực tuyến',
      'Kiểm soát trạng thái phát hành đề thi và luồng thi từ cấp phát mã đề đến Auto-save & Timeout Server',
      `
      <div style="display:grid; grid-template-columns: 330px 1fr; gap: 16px;">
        <div class="box box-slate" style="display:flex; flex-direction:column; gap:8px;">
          <div class="box-title" style="text-align:center;">A. VÒNG ĐỜI TRẠNG THÁI ĐỀ THI</div>
          <div class="box box-amber">
            <div class="box-title"><span class="pill pill-amber">DRAFT</span> Bản nháp</div>
            <ul class="compact">
              <li>Sửa metadata, chọn câu thủ công hoặc sinh theo ma trận (1–10 mã đề <span class="code">101..110</span>).</li>
              <li>Tự cân bằng tổng điểm <span class="code">BigDecimal = 10.00</span>.</li>
            </ul>
          </div>
          <div class="arrow-down">&darr; <span style="font-size:11px;font-weight:600;">publishExam(): kiểm câu hỏi &gt; 0, isActive, endTime</span></div>
          <div class="box box-green">
            <div class="box-title"><span class="pill pill-green">PUBLISHED</span> Đang mở thi</div>
            <ul class="compact">
              <li>Sinh viên nhìn thấy và vào thi trong khung giờ.</li>
              <li>Cấm sửa câu hỏi thuộc đề; loại trừ khỏi Kho tự luyện (<span class="code">V9</span>).</li>
            </ul>
          </div>
          <div class="arrow-down">&darr; <span style="font-size:11px;font-weight:600;">closeExam() (Giảng viên / Admin)</span></div>
          <div class="box box-red">
            <div class="box-title"><span class="pill pill-red">CLOSED</span> Đã đóng</div>
            <ul class="compact">
              <li>Ngừng nhận bài thi mới; giữ nguyên thống kê phổ điểm &amp; nhật ký vi phạm.</li>
            </ul>
          </div>
        </div>

        <div class="box box-blue" style="display:flex; flex-direction:column; gap:8px;">
          <div class="box-title" style="text-align:center;">B. LUỒNG PHÒNG THI TRỰC TUYẾN (<span class="code">StudentExamServiceImpl</span>)</div>
          <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px;">
            <div class="box" style="background:#FFF;">
              <div class="box-title">1. Khởi tạo / Tiếp tục lượt thi</div>
              <ul class="compact">
                <li>Kiểm tra <span class="code">PUBLISHED</span> &amp; khung giờ.</li>
                <li>Khóa <span class="code">PESSIMISTIC_WRITE</span> trên User + <span class="code">uk_attempt_exam_student_lock</span>.</li>
                <li>Phân bổ đều mã đề (Round-Robin) nếu đề có <span class="code">variants</span>.</li>
              </ul>
            </div>
            <div class="box" style="background:#FFF;">
              <div class="box-title">2. Làm bài trên <span class="code">take.html</span></div>
              <ul class="compact">
                <li>Xáo trộn câu hỏi &amp; đáp án theo seed cố định khi F5.</li>
                <li>Ẩn <span class="code">isCorrect</span>, <span class="code">explanation</span> và không nhúng widget AI.</li>
                <li>Đồng hồ đếm ngược tính từ <span class="code">startedAt + durationMinutes</span> trên Server.</li>
              </ul>
            </div>
            <div class="box" style="background:#FFF;">
              <div class="box-title">3. Auto-save, Vi phạm &amp; Heartbeat</div>
              <ul class="compact">
                <li><span class="code">POST /answers</span>: kiểm tra deadline (+10s buffer), lưu snapshot đáp án đúng.</li>
                <li><span class="code">visibilitychange</span>/<span class="code">blur</span> &rarr; <span class="code">POST /violations</span>; <span class="code">GET /status</span> mỗi 6s.</li>
                <li>Giám thị theo dõi live 5s/lần tại <span class="code">/monitor</span> (tiến độ + log vi phạm).</li>
              </ul>
            </div>
            <div class="box" style="background:#FFF;">
              <div class="box-title">4. Thu bài &amp; Chấm điểm</div>
              <ul class="compact">
                <li>Nộp tay (<span class="code">SUBMITTED</span>), hết giờ hay giám thị cưỡng bức (<span class="code">forceFinalizeAttempt</span> &rarr; <span class="code">TIMEOUT</span> + <span class="code">TEACHER_FORCE_SUBMIT</span>).</li>
                <li>Khóa <span class="code">findByIdForUpdate</span>, chấm <span class="code">BigDecimal = 10.00</span>; client tự chuyển về <span class="code">/result</span>.</li>
              </ul>
            </div>
          </div>
        </div>
      </div>`,
      [
        ['#FFFBEB', '#F59E0B', 'Trạng thái Bản nháp (DRAFT)'],
        ['#F0FDF4', '#22C55E', 'Trạng thái Đang mở thi (PUBLISHED)'],
        ['#FEF2F2', '#EF4444', 'Trạng thái Đã đóng (CLOSED)'],
        ['#EFF6FF', '#3B82F6', 'Phòng thi bảo vệ bởi Server Lock & Snapshot']
      ]
    )
  },

  {
    file: 'fig_3_1_layered_architecture.png',
    width: 960,
    html: () => wrapShell(
      'Kiến trúc Phân tầng Spring Boot 3.3.5 của Hệ thống EduQuiz AI',
      'Mô hình MVC Server-Side Rendering kết hợp RESTful API, Service Layer, JPA Specifications và Multi-AI Gateway',
      `
      <div style="display:flex; flex-direction:column; gap:8px;">
        <div class="box box-blue">
          <div class="box-title">Tầng 1: Presentation Layer (35 Templates Thymeleaf + Vanilla JS)</div>
          <div style="display:grid; grid-template-columns:repeat(3,1fr); gap:8px; font-size:11.5px;">
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BFDBFE;"><strong>Layout &amp; Design System:</strong><br><span class="code">fragments/layout.html</span>, <span class="code">app.css</span> (Swiss Editorial), Bootstrap 5.3</div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BFDBFE;"><strong>Tương tác AJAX &amp; Giám sát Live:</strong><br>Fetch API cho Auto-save, Heartbeat 6s, Giám sát 5s (<span class="code">monitor.html</span>), AI Preview</div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BFDBFE;"><strong>Trực quan hóa Dữ liệu:</strong><br>Chart.js 4.4.4 (Phổ điểm, Tỷ lệ đạt, Chương, Độ khó, Tiến bộ)</div>
          </div>
        </div>
        <div class="arrow-down">&darr; HTTP / HTTPS + Spring Security 6 FilterChain (RBAC, CSRF, Locked User, H2 Lock)</div>
        <div class="box box-purple">
          <div class="box-title">Tầng 2: Controller Layer (20 Controllers: 15 @Controller + 5 @RestController)</div>
          <div style="display:grid; grid-template-columns:repeat(3,1fr); gap:8px; font-size:11.5px;">
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #DDD6FE;"><strong>Cổng Admin:</strong><br><span class="code">AdminController</span>, <span class="code">AdminSettingsController</span></div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #DDD6FE;"><strong>Cổng Giảng viên:</strong><br><span class="code">TeacherSubject/Chapter/Question/Exam*</span>, <span class="code">TeacherExamProctoringController</span>, <span class="code">AiGenerationRestController</span></div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #DDD6FE;"><strong>Cổng Sinh viên &amp; AI:</strong><br><span class="code">StudentExam*</span>, <span class="code">StudentPracticeController</span>, <span class="code">ExamAutoSaveRestController</span>, <span class="code">AiAssistantRestController</span></div>
          </div>
        </div>
        <div class="arrow-down">&darr; DTO Mapping (73 DTOs) &amp; Bean Validation (@Valid)</div>
        <div class="box box-green">
          <div class="box-title">Tầng 3: Business Service Layer (14 Cặp Interface / ServiceImpl + @Transactional)</div>
          <div style="display:grid; grid-template-columns:repeat(3,1fr); gap:8px; font-size:11.5px;">
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BBF7D0;"><strong>AI &amp; Tài liệu:</strong><br><span class="code">PdfExtractorServiceImpl</span>, <span class="code">GeminiAiServiceImpl</span>, <span class="code">AiConfigServiceImpl</span>, <span class="code">AiAssistantServiceImpl</span></div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BBF7D0;"><strong>Ngân hàng, Đề &amp; Giám sát:</strong><br><span class="code">QuestionServiceImpl</span>, <span class="code">ExamServiceImpl</span>, <span class="code">ExamProctoringServiceImpl</span>, <span class="code">ExamStatisticsServiceImpl</span></div>
            <div style="background:#FFF;padding:6px 8px;border-radius:6px;border:1px solid #BBF7D0;"><strong>Thi &amp; Tự luyện:</strong><br><span class="code">StudentExamServiceImpl</span>, <span class="code">StudentPracticeServiceImpl</span>, <span class="code">AdminUserServiceImpl</span></div>
          </div>
        </div>
        <div class="arrow-down">&darr; Spring Data JPA (18 Repositories + 3 Specifications) &amp; RestClient</div>
        <div style="display:grid; grid-template-columns: 1.2fr 1fr; gap: 12px;">
          <div class="box box-slate">
            <div class="box-title">Tầng 4A: Data Access &amp; RDBMS (17 Entities)</div>
            <div style="font-size:11.5px;">MySQL 8.0 (<span class="code">InnoDB, utf8mb4</span>) &amp; H2 (<span class="code">MODE=MySQL</span>) cùng bộ script Migration <span class="code">V2–V9</span>.</div>
          </div>
          <div class="box box-amber">
            <div class="box-title">Tầng 4B: External Services</div>
            <div style="font-size:11.5px;">Google Gemini API, Groq, OpenRouter, Ollama Local (<span class="code">127.0.0.1:11434</span>) qua <span class="code">GeminiConfig</span>.</div>
          </div>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'Presentation & Client JS'],
        ['#F5F3FF', '#8B5CF6', 'Controllers & Spring Security'],
        ['#F0FDF4', '#22C55E', 'Service Layer (@Transactional & IDOR Guard)'],
        ['#F8FAFC', '#64748B', 'JPA Repositories & CSDL 17 bảng'],
        ['#FFFBEB', '#F59E0B', 'Multi-AI HTTP Gateway']
      ]
    )
  },

  {
    file: 'fig_3_2_multi_ai_gateway.png',
    width: 960,
    html: () => wrapShell(
      'Kiến trúc Điều phối Đa Nhà cung cấp AI & Cấu hình Động (AiConfigServiceImpl + GeminiConfig)',
      'Đổi Provider/Model trực tiếp không cần khởi động lại server; mã hóa AES-256-GCM và fallback 503 tự động',
      `
      <div style="display:grid; grid-template-columns: 270px 1fr 270px; gap: 14px; align-items: stretch;">
        <div class="box box-blue">
          <div class="box-title">1. Thứ tự phân giải Cấu hình</div>
          <ol style="padding-left:16px;font-size:11.5px;line-height:1.5;">
            <li><strong>DB (<span class="code">system_settings</span>):</strong> ưu tiên cao nhất, giải mã <span class="code">enc:v1:...</span> (AES-256-GCM).</li>
            <li><strong>OS Env:</strong> biến <span class="code">GEMINI_API_KEY</span>.</li>
            <li><strong>App Properties / <span class="code">.env</span>:</strong> cấu hình dự phòng.</li>
          </ol>
          <div style="margin-top:8px;padding:7px;background:#FEF2F2;border:1px solid #FCA5A5;border-radius:6px;font-size:11px;color:#991B1B;">
            <strong>Fail-fast Non-Dev:</strong><br><span class="code">@PostConstruct</span> chặn khởi động nếu thiếu <span class="code">AI_ENCRYPTION_SECRET</span> ở profile <span class="code">mysql</span>/prod.
          </div>
        </div>

        <div class="box box-amber" style="display:flex; flex-direction:column; justify-content:space-between;">
          <div class="box-title" style="text-align:center;">2. Gateway Hợp nhất (<span class="code">GeminiConfig</span>)</div>
          <div class="box" style="background:#FFF;padding:8px 10px;">
            <div style="font-weight:700;font-size:12px;">Kiểm tra &amp; Tự nhận diện Provider</div>
            <div style="font-size:11px;color:#334155;">Nhận diện theo Base URL hoặc tiền tố key (<span class="code">gsk_</span> Groq, <span class="code">sk-or-</span> OpenRouter).</div>
          </div>
          <div class="box" style="background:#FFF;padding:8px 10px;">
            <div style="font-weight:700;font-size:12px;">Byte-level <span class="code">RestClient.exchange()</span></div>
            <div style="font-size:11px;color:#334155;">Đọc raw UTF-8 bytes + giải nén GZIP, tránh lỗi <span class="code">UnknownContentTypeException</span> với <span class="code">application/octet-stream</span>.</div>
          </div>
          <div class="box" style="background:#FFF;padding:8px 10px;">
            <div style="font-weight:700;font-size:12px;">Bảo mật Log &amp; UI</div>
            <div style="font-size:11px;color:#334155;"><span class="code">maskApiKey()</span> hiển thị che mờ; <span class="code">redactApiKeyFromText()</span> xóa key khỏi mọi log/URL.</div>
          </div>
        </div>

        <div style="display:flex; flex-direction:column; gap:10px; justify-content:space-between;">
          <div class="box box-green">
            <div class="box-title">Nhánh A: Google Gemini Native</div>
            <ul class="compact">
              <li>Endpoint <span class="code">:generateContent</span> + <span class="code">application/json</span>.</li>
              <li><strong>Fallback 503:</strong> <span class="code">gemini-2.5-flash</span> quá tải &rarr; tự chuyển <span class="code">gemini-2.5-flash-lite</span>.</li>
            </ul>
          </div>
          <div class="box box-purple">
            <div class="box-title">Nhánh B: OpenAI-Compatible</div>
            <ul class="compact">
              <li>Endpoint <span class="code">/chat/completions</span> dùng chung cho <strong>Groq</strong>, <strong>OpenRouter</strong> và <strong>Ollama Local</strong>.</li>
              <li>Ollama tự đặt chunk budget <span class="code">6.000</span> ký tự, không yêu cầu API Key.</li>
            </ul>
          </div>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'Quản lý khóa AES-GCM & Thứ tự ưu tiên'],
        ['#FFFBEB', '#F59E0B', 'Xử lý HTTP Raw Bytes & Che giấu Secret'],
        ['#F0FDF4', '#22C55E', 'Gemini Native + Auto Fallback 503'],
        ['#F5F3FF', '#8B5CF6', 'Chuẩn OpenAI (/v1/chat/completions)']
      ]
    )
  },

  {
    file: 'fig_3_3_erd_17_tables.png',
    width: 1020,
    html: () => wrapShell(
      'Sơ đồ Thực thể - Liên kết (ERD) Tổng thể 17 Bảng Cơ sở Dữ liệu EduQuiz AI',
      'Phân tách 4 vùng nghiệp vụ chuẩn 3NF, bảo toàn Snapshot Audit và tương thích đồng bộ MySQL 8.0 / H2',
      `
      <div style="display:grid; grid-template-columns: 1fr 1fr; gap: 12px;">
        <div class="box box-blue">
          <div class="box-title">VÙNG 1: LÕI NGƯỜI DÙNG &amp; HỌC PHẦN (4 BẢNG)</div>
          <div style="display:grid; grid-template-columns:1fr 1fr; gap:8px; font-size:11px;">
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #93C5FD;">
              <strong>1. roles</strong><br><u>PK</u> id | name (UNIQUE)<br>description
            </div>
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #93C5FD;">
              <strong>2. users</strong><br><u>PK</u> id | <i>FK</i> role_id &rarr; roles<br>username (UQ), email (UQ), status
            </div>
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #93C5FD;">
              <strong>3. subjects</strong><br><u>PK</u> id | <i>FK</i> teacher_id &rarr; users<br>subject_code (UQ), subject_name, credit_hours
            </div>
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #93C5FD;">
              <strong>4. chapters</strong><br><u>PK</u> id | <i>FK</i> subject_id &rarr; subjects<br>UQ(subject_id, chapter_number), chapter_title
            </div>
          </div>
        </div>

        <div class="box box-green">
          <div class="box-title">VÙNG 2: NGÂN HÀNG CÂU HỎI &amp; CHIA SẺ V2, V8 (2 BẢNG)</div>
          <div style="display:grid; grid-template-columns:1.25fr 1fr; gap:8px; font-size:11px;">
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #86EFAC;">
              <strong>5. questions</strong><br><u>PK</u> id | <i>FK</i> subject_id, chapter_id, created_by<br>question_type (V2), difficulty_level, content, explanation, is_ai_generated, is_active, <strong>is_shared (V8)</strong>
            </div>
            <div style="background:#FFF;padding:7px;border-radius:6px;border:1px solid #86EFAC;">
              <strong>6. question_options</strong><br><u>PK</u> id | <i>FK</i> question_id &rarr; questions<br>option_label (A..F), content, is_correct
            </div>
          </div>
        </div>

        <div class="box box-amber">
          <div class="box-title">VÙNG 3: ĐỀ THI, ĐA MÃ ĐỀ V6–V7 &amp; GIÁM SÁT V3, V5 (7 BẢNG)</div>
          <div style="display:grid; grid-template-columns:1fr 1fr; gap:7px; font-size:10.8px;">
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>7. exams</strong>: <u>PK</u> id | <i>FK</i> subject_id, created_by | status, duration, shuffle_questions, <strong>shuffle_options (V6)</strong>, pass_score
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>8. exam_questions</strong>: <u>PK</u> id | <i>FK</i> exam_id, question_id | UQ(exam_id, question_id), points
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>9. exam_variants (V7)</strong>: <u>PK</u> id | <i>FK</i> exam_id | UQ(exam_id, variant_code)
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>10. exam_variant_questions (V7)</strong>: <u>PK</u> id | <i>FK</i> variant_id, question_id | UQ(variant_id, question_id), points
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;grid-column:1 / span 2;">
              <strong>11. exam_attempts</strong>: <u>PK</u> id | <i>FK</i> exam_id, <strong>variant_id (V7)</strong>, student_id | status, total_score, <strong>attempt_lock_key (UQ, V5)</strong>, <strong>violation_count (V5)</strong>
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>12. attempt_answers</strong>: <u>PK</u> id | <i>FK</i> attempt_id, question_id, selected_option_id | <strong>uk_attempt_question_option (V3)</strong>, 3 cột snapshot
            </div>
            <div style="background:#FFF;padding:6px;border-radius:5px;border:1px solid #FCD34D;">
              <strong>13. exam_attempt_violations (V5)</strong>: <u>PK</u> id | <i>FK</i> attempt_id | violation_type, details, occurred_at
            </div>
          </div>
        </div>

        <div class="box box-purple">
          <div class="box-title">VÙNG 4: TỰ LUYỆN TẬP V9 &amp; CẤU HÌNH HỆ THỐNG V4 (4 BẢNG)</div>
          <div style="display:flex; flex-direction:column; gap:7px; font-size:11px;">
            <div style="background:#FFF;padding:6px 8px;border-radius:5px;border:1px solid #C4B5FD;">
              <strong>14. system_settings (V4)</strong>: <u>PK</u> setting_key | setting_value (mã hóa <span class="code">enc:v1:...</span>), updated_at
            </div>
            <div style="background:#FFF;padding:6px 8px;border-radius:5px;border:1px solid #C4B5FD;">
              <strong>15. practice_sessions (V9)</strong>: <u>PK</u> id | <i>FK</i> student_id, subject_id | title, difficulty_filter, total_questions, correct_count, score, status
            </div>
            <div style="background:#FFF;padding:6px 8px;border-radius:5px;border:1px solid #C4B5FD;">
              <strong>16. practice_session_questions (V9)</strong>: <u>PK</u> id | <i>FK</i> session_id, question_id | UQ(session_id, question_order), UQ(session_id, question_id)
            </div>
            <div style="background:#FFF;padding:6px 8px;border-radius:5px;border:1px solid #C4B5FD;">
              <strong>17. practice_session_answers (V9)</strong>: <u>PK</u> id | <i>FK</i> session_id, question_id, selected_option_id | UQ(session_id, question_id, selected_option_id)
            </div>
          </div>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'Vùng 1: Người dùng & Học phần (4 bảng)'],
        ['#F0FDF4', '#22C55E', 'Vùng 2: Kho câu hỏi & Chia sẻ V8 (2 bảng)'],
        ['#FFFBEB', '#F59E0B', 'Vùng 3: Đề thi, Mã đề V7, Chống gian lận V5 (7 bảng)'],
        ['#F5F3FF', '#8B5CF6', 'Vùng 4: Tự luyện V9 & Cài đặt V4 (4 bảng)']
      ]
    )
  },

  {
    file: 'fig_3_4_security_architecture.png',
    width: 960,
    html: () => wrapShell(
      'Kiến trúc Bảo mật Đa lớp: RBAC, CSRF, Chống IDOR & Cổng Khóa AI Phòng thi',
      'Kết hợp phòng thủ tại Spring Security FilterChain, tầng Service ownership và tách biệt DOM phòng thi',
      `
      <div style="display:grid; grid-template-columns: repeat(4, 1fr); gap: 10px;">
        <div class="box box-red">
          <div class="box-title">Lớp 1: Xác thực &amp; FilterChain</div>
          <ul class="compact">
            <li><strong>BCrypt</strong> hash mật khẩu.</li>
            <li>Từ chối user <span class="code">LOCKED</span> ngay khi đăng nhập.</li>
            <li><span class="code">/h2-console/**</span>: <span class="code">denyAll()</span> mặc định; chỉ <span class="code">ADMIN</span> ở profile <span class="code">h2/dev</span>.</li>
            <li>URL RBAC + <span class="code">@EnableMethodSecurity</span>.</li>
          </ul>
        </div>
        <div class="box box-amber">
          <div class="box-title">Lớp 2: CSRF, XSS &amp; Secret</div>
          <ul class="compact">
            <li>Bật <strong>CSRF Token</strong> toàn cục cho form &amp; mọi Fetch API.</li>
            <li>Escape HTML mặc định (<span class="code">th:text</span>); thay <span class="code">innerHTML</span> bằng <span class="code">textContent</span>.</li>
            <li>Chống Formula Injection khi xuất CSV (<span class="code">=,+,-,@</span>).</li>
            <li>Mã hóa API Key <span class="code">AES-256-GCM</span>.</li>
          </ul>
        </div>
        <div class="box box-blue">
          <div class="box-title">Lớp 3: Chống IDOR Cấp Bản ghi</div>
          <ul class="compact">
            <li>Giảng viên: kiểm tra <span class="code">teacherId</span> trên Subject, Chapter, Question, Exam, Results &amp; Monitor/Proctoring API.</li>
            <li>Kho dùng chung: <span class="code">teacher2</span> chỉ xem/clone câu <span class="code">isShared &amp; isActive</span>, cấm sửa/xóa (<span class="code">403</span>).</li>
            <li>Sinh viên: kiểm tra <span class="code">studentId</span> trên <span class="code">ExamAttempt</span> (<span class="code">/status</span>, <span class="code">/answers</span>) &amp; <span class="code">PracticeSession</span>.</li>
          </ul>
        </div>
        <div class="box box-green">
          <div class="box-title">Lớp 4: Bảo vệ Phòng thi</div>
          <ul class="compact">
            <li><span class="code">take.html</span> không nhúng <span class="code">fragments/ai-widget</span>.</li>
            <li>DTO thi lọc bỏ hoàn toàn <span class="code">isCorrect</span> &amp; <span class="code">explanation</span>.</li>
            <li>Chặn <span class="code">/api/ai/assistant/chat</span> (<span class="code">HTTP 403</span>) &amp; <span class="code">/student/practice/**</span> khi đang <span class="code">IN_PROGRESS</span>.</li>
          </ul>
        </div>
      </div>`,
      [
        ['#FEF2F2', '#EF4444', 'Spring Security 6 FilterChain'],
        ['#FFFBEB', '#F59E0B', 'Chống CSRF, XSS, CSV Injection & Secret Leak'],
        ['#EFF6FF', '#3B82F6', 'Kiểm soát quyền sở hữu bản ghi (Anti-IDOR)'],
        ['#F0FDF4', '#22C55E', 'Cô lập phòng thi & Khóa AI khi đang thi']
      ]
    )
  },

  {
    file: 'fig_3_5_anti_cheat_multilayer.png',
    width: 960,
    html: () => wrapShell(
      'Cơ chế Chống Gian lận Đa lớp (V5, V6, V7): Đa mã đề, Đảo đáp án Tất định & Giám sát Audit',
      'Kết hợp đồng bộ hóa mã đề độc lập, seed ngẫu nhiên bất biến khi F5, khóa bi quan và nhật ký vi phạm',
      `
      <div style="display:grid; grid-template-columns: repeat(2, 1fr); gap: 12px;">
        <div class="box box-blue">
          <div class="box-title">1. Sinh Đa mã đề Độc lập &amp; Phân bổ Round-Robin (V7)</div>
          <ul class="compact">
            <li><span class="code">generateVariantsByMatrix()</span> sinh 1–10 mã (<span class="code">101..110</span>), ưu tiên câu ít lặp giữa các mã qua bảng đếm <span class="code">usageCountAcrossVariants</span>.</li>
            <li>Khi thí sinh vào thi: chọn mã đề theo <span class="code">floorMod(existingAttemptsCount, variants.size())</span>.</li>
            <li><span class="code">resolveQuestionForSaveAnswer()</span> từ chối nếu lưu câu hỏi không thuộc mã đề được phát.</li>
          </ul>
        </div>
        <div class="box box-purple">
          <div class="box-title">2. Xáo trộn Tất định theo Seed &amp; Snapshot (V6)</div>
          <ul class="compact">
            <li>Thứ tự câu hỏi: seed <span class="code">attemptId * 31L + 17L</span> (tải lại trang F5 giữ nguyên thứ tự).</li>
            <li>Đảo phương án (<span class="code">shuffle_options=true</span>): seed <span class="code">attemptId * 1009L + questionId * 53L</span>, tự động <strong>giữ nguyên</strong> câu <span class="code">TRUE_FALSE</span>.</li>
            <li>Lưu đồng thời nội dung câu, nội dung lựa chọn và <span class="code">correct_option_label_snapshot</span> vào <span class="code">attempt_answers</span>.</li>
          </ul>
        </div>
        <div class="box box-amber">
          <div class="box-title">3. Chống Thi/Nộp Trùng &amp; Đếm giờ Phía Server (V5)</div>
          <ul class="compact">
            <li>Khóa <span class="code">findByIdForUpdate</span> (<span class="code">PESSIMISTIC_WRITE</span>) + khóa duy nhất <span class="code">uk_attempt_exam_student_lock</span> (<span class="code">examId:studentId</span>).</li>
            <li>Hạn nộp tính theo <span class="code">startedAt + durationMinutes</span> trên server; quá hạn tự chốt <span class="code">TIMEOUT</span> và chấm điểm.</li>
          </ul>
        </div>
        <div class="box box-red">
          <div class="box-title">4. Giám sát Live &amp; Thu bài Cưỡng bức</div>
          <ul class="compact">
            <li><span class="code">visibilitychange</span>/<span class="code">window.blur</span> (debounce <span class="code">1500ms</span>) ghi <span class="code">exam_attempt_violations</span> (<span class="code">V5</span>).</li>
            <li>Phòng giám sát (<span class="code">/monitor</span>) polling 5s đếm tiến độ gom lô, xem modal vi phạm &amp; bấm <span class="code">force-submit</span> (<span class="code">TEACHER_FORCE_SUBMIT</span>).</li>
            <li>Heartbeat <span class="code">GET /status</span> (6s) tự đẩy thí sinh bị thu bài ra <span class="code">/result</span>; chặn AI <span class="code">403</span> &amp; tự luyện khi <span class="code">IN_PROGRESS</span>.</li>
          </ul>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'V7: Đa mã đề & Phân bổ đều'],
        ['#F5F3FF', '#8B5CF6', 'V6: Đảo đáp án ổn định & Snapshot'],
        ['#FFFBEB', '#F59E0B', 'V5: Khóa bi quan & Thời gian Server'],
        ['#FEF2F2', '#EF4444', 'V5 + Live Monitor: Audit, Thu bài & Khóa AI']
      ]
    )
  },

  {
    file: 'fig_3_6_question_sharing_protection.png',
    width: 960,
    html: () => wrapShell(
      'Cơ chế Chia sẻ Ngân hàng Câu hỏi (V8) & Quy tắc Bảo vệ Toàn vẹn Đề thi',
      'Phân tách quyền Tác giả vs Người dùng chung (QuestionSpecification) và khóa biến đổi câu hỏi đã khảo thí',
      `
      <div style="display:grid; grid-template-columns: 1fr 1fr; gap: 14px;">
        <div class="box box-green">
          <div class="box-title">A. CƠ CHẾ KHO DÙNG CHUNG (<span class="code">is_shared</span> - V8)</div>
          <div class="box" style="background:#FFF;margin-bottom:8px;">
            <div style="font-weight:700;font-size:12px;">Tab "Kho của tôi" (<span class="code">bankScope=MINE</span>)</div>
            <div style="font-size:11.3px;">Lọc <span class="code">createdBy.id == teacherId</span>. Tác giả được bật/tắt chia sẻ (<span class="code">toggle-share</span>), sửa, xóa, nhân bản trong kho.</div>
          </div>
          <div class="box" style="background:#FFF;">
            <div style="font-weight:700;font-size:12px;">Tab "Kho dùng chung" (<span class="code">bankScope=SHARED</span>)</div>
            <div style="font-size:11.3px;">Lọc bắt buộc <span class="code">isShared=true AND isActive=true</span>. Giảng viên khác (<span class="code">teacher2</span>) chỉ được:
              <ul class="compact" style="margin-top:4px;">
                <li>Xem chi tiết &amp; Dùng trực tiếp khi chọn câu thủ công vào đề (<span class="code">findReusableQuestionsForExam</span>).</li>
                <li>Nhân bản về Môn/Chương riêng (<span class="code">POST /clone-to-bank</span>).</li>
                <li><strong>Cấm (403 IDOR):</strong> Sửa, Xóa, Tắt kích hoạt, Tắt chia sẻ.</li>
              </ul>
            </div>
          </div>
        </div>

        <div class="box box-red">
          <div class="box-title">B. QUY TẮC BẢO VỆ ĐỀ THI (<span class="code">QuestionServiceImpl</span>)</div>
          <div class="box" style="background:#FFF;margin-bottom:8px;">
            <div style="font-weight:700;font-size:12px;">1. Khóa Chỉnh sửa (<span class="code">updateQuestion</span>)</div>
            <div style="font-size:11.3px;">Cấm sửa nếu <span class="code">attemptAnswerRepository.countByQuestion_Id &gt; 0</span> HOẶC câu hỏi đang thuộc đề <span class="code">PUBLISHED</span> / <span class="code">CLOSED</span> (trên cả <span class="code">exam_questions</span> và <span class="code">exam_variant_questions</span>).</div>
          </div>
          <div class="box" style="background:#FFF;margin-bottom:8px;">
            <div style="font-weight:700;font-size:12px;">2. Khóa Xóa cứng (<span class="code">deleteQuestion</span>)</div>
            <div style="font-size:11.3px;">Cấm xóa nếu <span class="code">countQuestionExamUsage &gt; 0</span> (đề chuẩn + mã đề) hoặc đã có lượt làm bài. Hướng dẫn tắt <span class="code">isActive=false</span>.</div>
          </div>
          <div class="box" style="background:#FFF;">
            <div style="font-weight:700;font-size:12px;">3. Giải pháp an toàn: Clone &amp; Deactivate</div>
            <div style="font-size:11.3px;">Dùng <span class="code">cloneQuestion()</span> tạo phiên bản mới để chỉnh sửa mà không làm sai lệch lịch sử điểm đã chấm.</div>
          </div>
        </div>
      </div>`,
      [
        ['#F0FDF4', '#22C55E', 'Chia sẻ có kiểm soát (V8) & Clone về kho riêng'],
        ['#FEF2F2', '#EF4444', 'Chốt chặn bảo vệ dữ liệu khảo thí & Lịch sử điểm']
      ]
    )
  },

  {
    file: 'fig_3_7_analytics_pipeline.png',
    width: 960,
    html: () => wrapShell(
      'Kiến trúc Phân tích Năng lực theo Chương, Độ khó & Khử Truy vấn N+1',
      'Tổng hợp thống kê đồng nhất cho cả đề đơn và đề đa mã đề, trực quan hóa Chart.js và xuất CSV UTF-8 BOM',
      `
      <div style="display:grid; grid-template-columns: 1fr 1fr 1fr; gap: 10px;">
        <div class="box box-blue">
          <div class="box-title">Bước 1: Chuẩn hóa &amp; Batch Fetch</div>
          <ul class="compact">
            <li>Tự chốt lượt <span class="code">IN_PROGRESS</span> đã quá hạn sang <span class="code">TIMEOUT</span>.</li>
            <li><strong>1 query</strong> tải <span class="code">ExamQuestion</span> / <span class="code">findByVariant_IdIn</span>.</li>
            <li><strong>1 query</strong> batch <span class="code">findByAttempt_IdIn(attemptIds)</span> thay vì truy vấn lặp theo từng sinh viên/câu.</li>
          </ul>
        </div>
        <div class="box box-purple">
          <div class="box-title">Bước 2: Gom nhóm Đa chiều</div>
          <ul class="compact">
            <li><strong>Phổ điểm:</strong> 5 khoảng <span class="code">[0-2)..[8-10]</span>, <span class="code">avg/min/max/passRate</span>.</li>
            <li><strong>Theo Chương (<span class="code">ChapterErrorStatDTO</span>):</strong> sắp xếp giảm dần theo tỷ lệ sai.</li>
            <li><strong>Theo Độ khó (<span class="code">DifficultyErrorStatDTO</span>):</strong> Dễ / Trung bình / Khó.</li>
            <li><strong>Theo Câu hỏi:</strong> kèm mã chương &amp; nhãn độ khó.</li>
          </ul>
        </div>
        <div class="box box-green">
          <div class="box-title">Bước 3: Đầu ra &amp; Báo cáo</div>
          <ul class="compact">
            <li>4 biểu đồ <strong>Chart.js</strong> trên <span class="code">results.html</span>.</li>
            <li>Lọc nhanh thí sinh có cảnh báo rời màn hình (<span class="code">onlyViolations=true</span>).</li>
            <li><span class="code">exportExamResultsToCsv()</span>: tiền tố <strong>UTF-8 BOM</strong> (<span class="code">0xEF 0xBB 0xBF</span>) + <span class="code">escapeCsv()</span> chống Formula Injection.</li>
          </ul>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'Batch Query loại bỏ N+1'],
        ['#F5F3FF', '#8B5CF6', 'Tổng hợp đa chiều Chương / Độ khó'],
        ['#F0FDF4', '#22C55E', 'Chart.js & Xuất CSV an toàn tiếng Việt']
      ]
    )
  },

  {
    file: 'fig_3_8_practice_mode_flow.png',
    width: 960,
    html: () => wrapShell(
      'Luồng Sinh viên Tự tạo Đề Luyện tập (V9) với 2 Chốt chặn Bảo mật Khảo thí',
      'Hoạt động độc lập trên 3 bảng practice_sessions*, tách biệt khỏi exam_attempts và không làm lộ đề thi đang mở',
      `
      <div style="display:flex; flex-direction:column; gap:10px;">
        <div style="display:grid; grid-template-columns: 1fr 1fr; gap: 12px;">
          <div class="box box-red">
            <div class="box-title">CHỐT CHẶN 1: Khóa khi Đang Thi thật (<span class="code">IN_PROGRESS</span>)</div>
            <div style="font-size:11.5px;">Mọi route <span class="code">/student/practice/**</span> và API <span class="code">/api/chapters</span> kiểm tra <span class="code">studentExamService.hasActiveInProgressAttempt(studentId)</span>. Nếu đang thi thật &rarr; redirect về <span class="code">/student/exams</span> hoặc trả <span class="code">HTTP 403</span>.</div>
          </div>
          <div class="box box-amber">
            <div class="box-title">CHỐT CHẶN 2: Loại trừ Đề Đang Mở (<span class="code">PUBLISHED</span>)</div>
            <div style="font-size:11.5px;"><span class="code">PracticeQuestionRepository</span> lọc <span class="code">isActive = true</span> AND <span class="code">NOT EXISTS</span> trong <span class="code">ExamQuestion</span> (<span class="code">PUBLISHED</span>) AND <span class="code">NOT EXISTS</span> trong <span class="code">ExamVariantQuestion</span> (<span class="code">PUBLISHED</span>).</div>
          </div>
        </div>
        <div style="display:grid; grid-template-columns: repeat(4, 1fr); gap: 8px;">
          <div class="box box-blue">
            <div class="box-title">1. Cấu hình đề</div>
            <div style="font-size:11.2px;">Chọn Môn, nhiều Chương, Độ khó &amp; Số câu (<span class="code">1–50</span>). Hiển thị đúng quỹ câu hợp lệ.</div>
          </div>
          <div class="box box-purple">
            <div class="box-title">2. Khởi tạo Session</div>
            <div style="font-size:11.2px;">Lưu <span class="code">practice_sessions</span> (<span class="code">IN_PROGRESS</span>). Không ghi vào <span class="code">exam_attempts</span>.</div>
          </div>
          <div class="box box-slate">
            <div class="box-title">3. Làm bài an toàn</div>
            <div style="font-size:11.2px;">Đảo đáp án theo <span class="code">sessionId*1009 + qId*31</span>; ẩn <span class="code">isCorrect</span> &amp; <span class="code">explanation</span>.</div>
          </div>
          <div class="box box-green">
            <div class="box-title">4. Chấm &amp; Xem giải thích</div>
            <div style="font-size:11.2px;">Nộp bài tính điểm thang 10 (<span class="code">COMPLETED</span>), kiểm IDOR sở hữu trước khi xem giải thích.</div>
          </div>
        </div>
      </div>`,
      [
        ['#FEF2F2', '#EF4444', 'Chốt chặn đang thi thật (403 / Redirect)'],
        ['#FFFBEB', '#F59E0B', 'Chốt chặn SQL loại câu thuộc đề PUBLISHED'],
        ['#F0FDF4', '#22C55E', 'Phiên tự luyện tập độc lập trên V9']
      ]
    )
  },

  {
    file: 'fig_4_1_sitemap.png',
    width: 980,
    html: () => wrapShell(
      'Bản đồ Điều hướng Màn hình Tổng thể (Sitemap) Theo 3 Cổng Vai trò',
      'Cấu trúc điều hướng phân quyền từ Cổng Đăng nhập tới 35 giao diện Thymeleaf của Admin, Giảng viên và Sinh viên',
      `
      <div style="display:flex; flex-direction:column; gap:10px;">
        <div style="display:flex; justify-content:center;">
          <div class="box box-slate" style="width:420px; text-align:center; padding:8px 14px;">
            <div class="box-title" style="margin-bottom:2px;">Trang chủ (<span class="code">/</span>) &amp; Đăng nhập (<span class="code">/login</span>)</div>
            <div style="font-size:11.2px; color:#334155;"><span class="code">CustomAuthenticationSuccessHandler</span> điều hướng tự động theo Role</div>
          </div>
        </div>
        <div style="display:grid; grid-template-columns: repeat(3, 1fr); gap: 12px;">
          <div class="box box-red">
            <div class="box-title">CỔNG ADMIN (<span class="code">/admin/**</span>)</div>
            <ul class="compact">
              <li><span class="code">/admin/dashboard</span> — KPI tổng quan</li>
              <li><span class="code">/admin/users</span> — Danh sách, khóa/mở, reset</li>
              <li><span class="code">/admin/users/create</span>, <span class="code">/{id}/edit</span> — Form + Import CSV</li>
              <li><span class="code">/admin/exams</span> — Giám sát &amp; đóng đề khẩn cấp</li>
              <li><span class="code">/admin/settings</span> — Cấu hình Multi-AI &amp; Test Live</li>
            </ul>
          </div>
          <div class="box box-blue">
            <div class="box-title">CỔNG GIẢNG VIÊN (<span class="code">/teacher/**</span>)</div>
            <ul class="compact">
              <li><span class="code">/teacher/dashboard</span> — Bảng điều khiển</li>
              <li><span class="code">/teacher/subjects</span> &amp; <span class="code">/teacher/chapters</span></li>
              <li><span class="code">/teacher/questions</span> — Tab <em>Kho của tôi</em> &amp; <em>Kho dùng chung</em></li>
              <li><span class="code">/teacher/ai-generator</span> — Số hóa PDF &amp; Preview</li>
              <li><span class="code">/teacher/exams</span> &amp; <span class="code">/{id}</span> — Ma trận, Đa mã đề <span class="code">101..110</span></li>
              <li><span class="code">/teacher/exams/{id}/monitor</span> — Giám sát trực tiếp &amp; Thu bài</li>
              <li><span class="code">/teacher/exams/{id}/results</span> &amp; <span class="code">/attempts/{aid}</span></li>
            </ul>
          </div>
          <div class="box box-green">
            <div class="box-title">CỔNG SINH VIÊN (<span class="code">/student/**</span>)</div>
            <ul class="compact">
              <li><span class="code">/student/dashboard</span> — Tổng quan học tập</li>
              <li><span class="code">/student/exams</span> — Kỳ thi đang mở</li>
              <li><span class="code">/student/attempts/{id}/take</span> — Phòng thi (<em>Ẩn AI Widget</em>)</li>
              <li><span class="code">/student/attempts/{id}/result</span> — Điểm + Luyện AI</li>
              <li><span class="code">/student/history</span>, <span class="code">/mistakes</span>, <span class="code">/analytics</span></li>
              <li><span class="code">/student/practice/**</span> — Tự tạo đề &amp; Ôn tập (<span class="code">V9</span>)</li>
            </ul>
          </div>
        </div>
      </div>`,
      [
        ['#FEF2F2', '#EF4444', 'Nhánh Quản trị viên (ROLE_ADMIN)'],
        ['#EFF6FF', '#3B82F6', 'Nhánh Giảng viên (ROLE_TEACHER)'],
        ['#F0FDF4', '#22C55E', 'Nhánh Sinh viên (ROLE_STUDENT)']
      ]
    )
  },

  {
    file: 'fig_5_1_deployment_migrations.png',
    width: 980,
    html: () => wrapShell(
      'Mô hình Triển khai Kép (H2 / MySQL 8.0) & Chuỗi Migration Tiến–Lùi V2–V9',
      'Khả năng vận hành zero-config với H2 MODE=MySQL hoặc sản xuất trên MySQL 8.0 InnoDB kèm kiểm chứng lint tự động',
      `
      <div style="display:flex; flex-direction:column; gap:12px;">
        <div style="display:grid; grid-template-columns: 1fr 1fr; gap: 12px;">
          <div class="box box-blue">
            <div class="box-title">Profile Phát triển / Demo (<span class="code">h2</span> — Mặc định)</div>
            <ul class="compact">
              <li><span class="code">jdbc:h2:file:./data/aiquiz_db;MODE=MySQL;DATABASE_TO_LOWER=TRUE</span></li>
              <li>Hibernate <span class="code">ddl-auto=update</span> tự tạo đủ 17 bảng + <span class="code">DataSeeder</span> nạp dữ liệu mẫu.</li>
              <li>Tích hợp Ollama Local (<span class="code">qwen2.5:3b</span>) chạy demo offline 100%.</li>
            </ul>
          </div>
          <div class="box box-green">
            <div class="box-title">Profile Sản xuất (<span class="code">SPRING_PROFILES_ACTIVE=mysql</span>)</div>
            <ul class="compact">
              <li>MySQL 8.0+ (<span class="code">InnoDB, utf8mb4_unicode_ci</span>), kết nối <span class="code">mysql-connector-j</span>.</li>
              <li>Bắt buộc biến <span class="code">AI_ENCRYPTION_SECRET</span> (fail-fast nếu thiếu).</li>
              <li>Nâng cấp DB đang vận hành theo đúng thứ tự <span class="code">V2 &rarr; V9</span> trước khi khởi động app.</li>
            </ul>
          </div>
        </div>
        <div class="box box-slate">
          <div class="box-title">Chuỗi Kịch bản SQL Migration &amp; Rollback (<span class="code">src/main/resources/db/migration/</span>)</div>
          <div style="display:grid; grid-template-columns: repeat(8, 1fr); gap: 6px; font-size:10.5px; text-align:center;">
            ${[
              ['V2', 'question_type & subject_id', '#DBEAFE', '#3B82F6'],
              ['V3', 'MULTIPLE_CHOICE unique key', '#DBEAFE', '#3B82F6'],
              ['V4', 'system_settings động', '#EDE9FE', '#8B5CF6'],
              ['V5', 'attempt_lock & violation log', '#FEE2E2', '#EF4444'],
              ['V6', 'shuffle_options trên exams', '#FEF3C7', '#F59E0B'],
              ['V7', 'exam_variants & variant_id', '#FEF3C7', '#F59E0B'],
              ['V8', 'is_shared kho dùng chung', '#DCFCE7', '#22C55E'],
              ['V9', '3 bảng practice_sessions*', '#EDE9FE', '#8B5CF6'],
            ].map(([ver, desc, bg, bd]) => `
              <div style="background:${bg};border:1.5px solid ${bd};border-radius:6px;padding:6px 4px;">
                <div style="font-weight:800;font-size:12px;">${ver}</div>
                <div style="margin-top:3px;line-height:1.25;">${desc}</div>
                <div style="margin-top:4px;font-size:9.5px;color:#334155;">+ rollback_${ver}</div>
              </div>
            `).join('')}
          </div>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#3B82F6', 'Profile H2 & Nền tảng Câu hỏi (V2–V3)'],
        ['#FEF2F2', '#EF4444', 'Khóa lượt thi & Giám sát (V5)'],
        ['#FFFBEB', '#F59E0B', 'Đảo đáp án & Đa mã đề (V6–V7)'],
        ['#F0FDF4', '#22C55E', 'Profile MySQL 8.0 & Kho chia sẻ (V8)'],
        ['#F5F3FF', '#8B5CF6', 'Cấu hình động V4 & Tự luyện V9']
      ]
    )
  },

  {
    file: 'fig_5_2_benchmark_and_tests.png',
    width: 980,
    html: () => wrapShell(
      'Biểu đồ Kết quả Kiểm thử Tự động (304/304 Tests PASS) & Thực nghiệm Benchmark AI',
      'Số liệu tổng hợp trực tiếp từ mvn test (32 suites) và đo thực nghiệm Ollama qwen2.5:3b trên docs/benchmark-ai.md',
      `
      <div style="display:grid; grid-template-columns: 1.1fr 1fr; gap: 14px;">
        <div class="box box-blue">
          <div class="box-title">A. PHÂN BỐ 304 UNIT &amp; INTEGRATION TESTS PASS (32 SUITES)</div>
          <div style="display:flex;flex-direction:column;gap:7px;margin-top:6px;">
            ${[
              ['Ngân hàng Câu hỏi & Chia sẻ (Question* + Sharing)', 43, '#2563EB'],
              ['Phòng thi, Nộp bài & Tự luyện (StudentExam* + Practice*)', 51, '#16A34A'],
              ['Xác thực, Bảo mật, Admin & Lint (Security + Admin* + Lint)', 52, '#DC2626'],
              ['Đề thi, Mã đề, Giám sát Live & Thống kê (Exam* + Proctoring)', 49, '#D97706'],
              ['Pipeline AI, PDFBox & Config (Gemini + Pdf + Assistant + Config)', 66, '#7C3AED'],
              ['Môn học, Chương & Entity Core (Subject* + Entity + App)', 43, '#0891B2'],
            ].map(([label, count, color]) => `
              <div>
                <div style="display:flex;justify-content:space-between;font-size:11px;margin-bottom:2px;">
                  <span style="font-weight:600;">${label}</span>
                  <span style="font-weight:700;color:${color};">${count}/${count} PASS</span>
                </div>
                <div style="height:12px;background:#E2E8F0;border-radius:6px;overflow:hidden;">
                  <div style="height:100%;width:${Math.round((count/70)*100)}%;background:${color};border-radius:6px;"></div>
                </div>
              </div>
            `).join('')}
          </div>
          <div style="margin-top:10px;padding:7px 9px;background:#DCFCE7;border:1px solid #86EFAC;border-radius:6px;font-size:11.5px;color:#166534;font-weight:700;">
            Tổng cộng: 304/304 tests PASS &bull; 0 Failures &bull; 0 Errors &bull; 0 Skipped
          </div>
        </div>

        <div class="box box-amber">
          <div class="box-title">B. BENCHMARK AI (OLLAMA qwen2.5:3b) &amp; SMOKE HTTP</div>
          <div style="display:flex;flex-direction:column;gap:7px;margin-top:6px;">
            ${[
              ['Case 1: de1.pdf (4.074 ký tự, 3 câu)', '14.39s', '100% JSON | 3/3 câu', 66, '#2563EB'],
              ['Case 2: Bài giảng CSDL (975 ký tự, 5 câu)', '15.77s', '100% JSON | 5/5 câu', 72, '#16A34A'],
              ['Case 3a: Trước tối ưu chunk 12k (4 câu)', '9.28s', 'Hụt quota: chỉ đạt 2/4 câu', 42, '#EF4444'],
              ['Case 3b: Sau tối ưu chunk 6k (3 chunks)', '21.88s', '100% JSON | đủ 4/4 câu', 100, '#7C3AED'],
              ['Case 4: Trợ lý AI (WHERE vs HAVING)', '4.29s', '950 ký tự chính xác', 20, '#0891B2'],
            ].map(([name, time, note, pct, color]) => `
              <div>
                <div style="display:flex;justify-content:space-between;font-size:11px;margin-bottom:2px;">
                  <span style="font-weight:600;">${name}</span>
                  <span style="font-weight:700;color:${color};">${time} (${note})</span>
                </div>
                <div style="height:11px;background:#E2E8F0;border-radius:6px;overflow:hidden;">
                  <div style="height:100%;width:${pct}%;background:${color};border-radius:6px;"></div>
                </div>
              </div>
            `).join('')}
          </div>
          <div style="margin-top:10px;padding:7px 9px;background:#FFF;border:1px solid #FCD34D;border-radius:6px;font-size:11px;color:#334155;">
            <strong>HTTP Smoke Test (8099):</strong> <span class="code">POST /api/ai/assistant/chat</span> khi đang thi trả <strong>403 Forbidden (62 ms)</strong>; <span class="code">POST /violations</span> trả <strong>200 OK (11 ms)</strong>.
          </div>
        </div>
      </div>`,
      [
        ['#EFF6FF', '#2563EB', 'Nhóm Kiểm thử Nghiệp vụ & Bảo mật (32 Suites = 304 Tests)'],
        ['#FFFBEB', '#D97706', 'Thực nghiệm Latency & Độ đạt JSON Ollama qwen2.5:3b']
      ]
    )
  }
];

async function run() {
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  const page = await browser.newPage({ deviceScaleFactor: 2 });
  for (const d of diagrams) {
    const html = d.html();
    await page.setViewportSize({ width: d.width, height: 600 });
    await page.setContent(html, { waitUntil: 'load' });
    const box = await page.locator('.diagram-frame').boundingBox();
    const outPath = path.join(OUT_DIR, d.file);
    await page.locator('.diagram-frame').screenshot({ path: outPath });
    console.log(`Rendered ${d.file} (${Math.round(box.width * 2)}x${Math.round(box.height * 2)} px)`);
  }
  await browser.close();
}

run().catch(err => {
  console.error('DIAGRAM ERROR:', err);
  process.exit(1);
});
