const byId = id => document.getElementById(id);
const profiles = [
  [300,275,255,280,320,405,455,485,412,330,273,158,92,68,60,91,152,236,364,442,470,396,364,322],
  [65,48,35,57,72,120,190,280,325,419,392,411,364,355,380,448,490,475,399,349,290,210,110,77],
  Array(24).fill(230)
];
const fields = ['name','hours','watts','earliest','deadline'];
const labels = [...document.querySelectorAll('.headings span')].map(x => x.textContent);

function addRow(values) {
  const row = document.createElement('div');
  row.className = 'row';
  fields.forEach((field, i) => {
    const input = document.createElement('input');
    input.type = i ? 'number' : 'text';
    input.required = true;
    input.setAttribute('aria-label', labels[i]);
    input.min = i === 3 ? 0 : 1;
    input.max = i === 2 ? 1000000 : 24;
    input.maxLength = 48;
    input.value = values[i];
    row.append(input);
  });
  const remove = document.createElement('button');
  remove.type = 'button';
  remove.textContent = '×';
  remove.setAttribute('aria-label','Supprimer la tâche');
  remove.onclick = () => { row.remove(); invalidate(); };
  row.append(remove);
  byId('rows').append(row);
}

let revision = 0;
function invalidate() {
  revision++;
  byId('report').hidden = true;
  byId('error').textContent = '';
}

function draw({early, optimized}, grid) {
  const grams = mg => (mg/1000).toLocaleString('fr-FR',{maximumFractionDigits:1}) + ' g';
  byId('early').textContent = grams(early.milligrams);
  byId('optimized').textContent = grams(optimized.milligrams);
  const gain = early.milligrams ? 1 - optimized.milligrams / early.milligrams : 0;
  byId('saving').textContent = gain.toLocaleString('fr-FR',{style:'percent',maximumFractionDigits:1});
  for (const id of ['chart','axis','lanes']) byId(id).replaceChildren();
  grid.forEach((value,h) => {
    const bar = document.createElement('div');
    const used = optimized.slots.some(s => s.start <= h && h < s.end);
    bar.className = used ? 'bar used' : 'bar';
    bar.title = h + ' h · ' + value + ' g CO₂e/kWh';
    bar.style.height = value/5 + '%';
    byId('chart').append(bar);
    if (h % 3 === 0) {
      const tick = document.createElement('span');
      tick.style.gridColumn = 'span 3';
      tick.textContent = String(h).padStart(2,'0') + ' h';
      byId('axis').append(tick);
    }
  });
  for (const plan of [early, optimized]) {
    const lane = document.createElement('div');
    lane.className = 'lane';
    lane.setAttribute('aria-label',plan === early ? 'Au plus tôt' : 'Optimisé');
    for (const slot of plan.slots) {
      const block = document.createElement('div');
      block.className = 'slot';
      block.style.gridColumn = (slot.start+1) + ' / ' + (slot.end+1);
      block.textContent = slot.name;
      block.title = slot.name + ' · ' + slot.start + '–' + slot.end + ' h · ' + grams(slot.milligrams);
      lane.append(block);
    }
    byId('lanes').append(lane);
  }
  byId('report').hidden = false;
}

async function run() {
  const current = ++revision;
  const intensity = profiles[byId('profile').selectedIndex];
  const jobs = [...byId('rows').children].map(row => Object.fromEntries(
    fields.map((key,i) => [key, i ? row.children[i].valueAsNumber : row.children[i].value.trim()])
  ));
  try {
    const response = await fetch('/api/plan', {method:'POST',
      headers:{'Content-Type':'application/json'}, body:JSON.stringify({intensity,jobs})});
    const data = await response.json();
    if (current !== revision) return;
    if (!response.ok) throw Error(data.error || 'Paramètres invalides');
    byId('error').textContent = '';
    draw(data,intensity);
  } catch (error) {
    if (current === revision) {
      invalidate();
      byId('error').textContent = error.message;
    }
  }
}

addRow(['Indexation',3,420,0,12]);
addRow(['Modèle IA',5,1800,4,22]);
addRow(['Sauvegarde',3,350,0,24]);
byId('jobs').oninput = invalidate;
byId('jobs').onsubmit = event => { event.preventDefault(); run(); };
byId('profile').onchange = () => byId('jobs').requestSubmit();
byId('add').onclick = () => {addRow(['Tâche '+(byId('rows').childElementCount+1),1,500,0,24]); invalidate();};
run();
