// 사진 한 장 → 캐릭터 기준 이미지 → 과장 표정 세트 (Gemini 이미지 모델)
// 사용법: NODE_USE_ENV_PROXY=1 node gen/make-set.mjs <사진.jpg> <출력폴더> [모델ID]
// API 키는 x-goog-api-key 헤더로 들어가요. 클라우드 세션에서는 프록시가 넣어 주고,
// 내 컴퓨터에서는 GEMINI_API_KEY 환경 변수에 넣으면 돼요.
import fs from 'node:fs/promises';
import path from 'node:path';

const [,, photo, outDir = 'out', modelArg] = process.argv;
if (!photo) { console.error('사용법: node gen/make-set.mjs <사진> <출력폴더> [모델ID]'); process.exit(1); }
const KEY = process.env.GEMINI_API_KEY || 'proxy-injected';
const API = 'https://generativelanguage.googleapis.com/v1beta';

const STYLE = `귀여운 한국 메신저 이모티콘 캐릭터 스타일. 2~2.5등신(머리가 아주 크고 몸은 작게), 굵고 깔끔한 검은 외곽선, 단순한 평면 채색과 약한 그림자 하나.
피부는 매끈하고 깨끗한 단색으로. 주름(이마 주름, 팔자주름, 눈가·눈밑 주름, 목주름), 다크서클, 잡티, 모공, 수염 자국, 사실적인 피부 질감은 절대 그리지 마.
얼굴 선은 최소한으로: 눈, 눈썹, 작은 코, 입만. 웃거나 찡그리는 표정에서도 주름선은 넣지 마. 실제 나이보다 어리고 귀여운 동안 느낌으로.
배경은 아무것도 없는 순수한 흰색(#FFFFFF). 캐릭터 하나만, 가운데에, 머리부터 허리까지 보이게. 글자·말풍선·테두리·워터마크는 넣지 마.`;

const BASE = `이 사진 속 사람을 이모티콘 캐릭터로 다시 그려 줘.
반드시 닮게: 얼굴형, 헤어스타일과 머리색, 눈썹 모양, 안경 같은 소품, 피부톤, 옷 색을 유지해. 실제로 기른 수염이나 안경처럼 뚜렷한 특징만 살리고, 주름·잡티 같은 피부 디테일은 닮게 그리지 말고 빼.
표정은 편안한 미소.
${STYLE}`;

// 표정은 '과장되고 웃기게'가 핵심
const EXPRS = [
  ['laugh', 'ㅋㅋㅋ 배꼽 빠지게 웃음: 눈은 꽉 감겨 초승달, 입은 얼굴 반만큼 크게 벌리고, 눈물 한 방울 찔끔, 몸을 젖히며 배를 잡음'],
  ['thanks', '고마워: 두 손을 모으고 반짝이는 큰 눈, 볼 빨개짐, 머리 위에 작은 하트'],
  ['shock', '깜짝 놀람: 눈알이 튀어나올 듯 동그랗게, 동공은 아주 작게, 턱이 바닥까지 빠질 듯 입을 세로로 길게 벌림, 두 손으로 볼을 감쌈, 머리카락이 쭈뼛 섬, 식은땀'],
  ['cry', '엉엉 울음: 눈물이 폭포처럼 양쪽으로 쏟아짐, 입은 물결 모양으로 크게 벌리고 콧물 살짝, 눈썹은 팔자'],
  ['fighting', '화이팅: 주먹을 불끈 쥐고 들어 올림, 눈에 불꽃, 이를 드러낸 자신만만한 웃음, 땀 한 방울'],
  ['love', '사랑해: 눈이 하트 모양, 두 팔로 머리 위에 큰 하트, 볼이 아주 빨갛게'],
  ['serious', '심각/정색: 눈을 가늘게 뜨고 눈썹을 바짝 모아 내림, 입은 일자로 꾹 다묾, 얼굴 위쪽에 만화식 어두운 세로줄, 팔짱'],
  ['sleepy', '졸림/굿밤: 눈은 반쯤 감겨 축 처지고, 코에 콧물 풍선, 베개를 안고 있음, 입가에 침 살짝'],
];
const EXPR_PROMPT = (desc) => `첨부한 캐릭터와 완전히 같은 캐릭터야(얼굴, 헤어, 옷, 색, 그림체 그대로).
표정과 몸짓만 바꿔서 아주 과장되고 웃기게 그려 줘: ${desc}.
${STYLE}`;

async function pickModel() {
  if (modelArg) return modelArg;
  const r = await fetch(`${API}/models?pageSize=200`, { headers: { 'x-goog-api-key': KEY } });
  if (!r.ok) throw new Error(`모델 목록을 못 받았어요: ${r.status} ${await r.text()}`);
  const { models = [] } = await r.json();
  const img = models.map(m => m.name.replace('models/', '')).filter(n => /image/.test(n) && !/imagen/.test(n));
  console.log('이미지 모델 후보:', img.join(', '));
  // 최신 Flash 이미지 모델을 우선
  const pref = img.filter(n => /flash/.test(n)).sort().reverse();
  if (!pref.length && !img.length) throw new Error('이미지 생성 모델을 찾지 못했어요. 세 번째 인자로 모델 ID를 주세요.');
  return pref[0] || img[0];
}

async function gen(model, prompt, imgB64, mime = 'image/png') {
  const body = {
    contents: [{ role: 'user', parts: [{ inline_data: { mime_type: mime, data: imgB64 } }, { text: prompt }] }],
    generationConfig: { responseModalities: ['IMAGE'], imageConfig: { aspectRatio: '1:1' } },
  };
  for (let attempt = 1; attempt <= 2; attempt++) {
    const r = await fetch(`${API}/models/${model}:generateContent`, {
      method: 'POST', headers: { 'content-type': 'application/json', 'x-goog-api-key': KEY }, body: JSON.stringify(body),
    });
    const j = await r.json().catch(() => ({}));
    if (!r.ok) { if (attempt === 2 || r.status < 500) throw new Error(`${r.status} ${JSON.stringify(j).slice(0, 400)}`); continue; }
    const part = j.candidates?.[0]?.content?.parts?.find(p => p.inlineData || p.inline_data);
    const data = part?.inlineData?.data || part?.inline_data?.data;
    if (data) return Buffer.from(data, 'base64');
    if (attempt === 2) throw new Error('이미지가 오지 않았어요: ' + JSON.stringify(j).slice(0, 400));
  }
}

const model = await pickModel();
console.log('사용 모델:', model);
await fs.mkdir(outDir, { recursive: true });
const photoB64 = (await fs.readFile(photo)).toString('base64');
const mime = /\.png$/i.test(photo) ? 'image/png' : 'image/jpeg';

let t = Date.now();
const base = await gen(model, BASE, photoB64, mime);
await fs.writeFile(path.join(outDir, '00-base.png'), base);
console.log(`기준 캐릭터 완료 (${((Date.now() - t) / 1000).toFixed(1)}초)`);

const baseB64 = base.toString('base64');
const results = await Promise.allSettled(EXPRS.map(async ([name, desc], i) => {
  const s = Date.now();
  const png = await gen(model, EXPR_PROMPT(desc), baseB64);
  const f = path.join(outDir, `${String(i + 1).padStart(2, '0')}-${name}.png`);
  await fs.writeFile(f, png);
  console.log(`${name} 완료 (${((Date.now() - s) / 1000).toFixed(1)}초)`);
}));
results.forEach((r, i) => r.status === 'rejected' && console.error(`${EXPRS[i][0]} 실패:`, r.reason.message));
console.log('전체', ((Date.now() - t) / 1000).toFixed(1), '초');
