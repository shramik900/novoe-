/* Znanie 3D — functional world map layer. Uses the existing offline question bank and local progress. */
(function(){
 'use strict';
 const mapNames={
  math:['🔢','Гора чисел','Математические испытания'],
  rus:['🔤','Башня слова','Грамотность и язык'],
  lit:['📚','Библиотека историй','Чтение и литература'],
  eng:['🇬🇧','Остров английского','Слова и грамматика'],
  sci:['🌱','Зелёный архипелаг','Окружающий мир'],
  hist:['🏛️','Долина времени','Исторические эпохи'],
  geo:['🌍','Атлас-планета','Географические открытия'],
  bio:['🧬','Живая лаборатория','Живые организмы'],
  phys:['⚛️','Физическая станция','Законы природы'],
  chem:['🧪','Алхимическая лаборатория','Вещества и реакции'],
  info:['💻','Кибер-город','Алгоритмы и код'],
  soc:['⚖️','Город общества','Человек и право'],
  obzr:['🛟','Остров безопасности','Безопасные решения'],
  tat:['🕌','Остров татарского языка','Сүзлек һәм грамматика'],
  tatlit:['📜','Сад татарской литературы','Халык иҗаты һәм язучылар']
 };
 function esc(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
 function progressCount(){return Math.max(0,Number(typeof done!=='undefined'?done:0)||0);}
 function render(){
  const root=document.getElementById('worldLocations');if(!root)return;
  const allowed=(typeof gradeSubjects!=='undefined'&&gradeSubjects[grade])||(typeof gradeSubjects!=='undefined'&&gradeSubjects[5])||[];
  const total=progressCount(),level=1+Math.floor(total/10),pct=Math.min(100,(total%10)*10);
  let shell=document.getElementById('world3dShell');
  if(!shell){
   shell=document.createElement('section');shell.id='world3dShell';shell.className='world3d-shell';
   root.insertAdjacentElement('afterend',shell);
  }
  const cards=allowed.map(key=>{
   const d=mapNames[key]||['✨',key,'Учебное испытание'];
   const meta=(typeof subjectMeta!=='undefined')?subjectMeta[key]:null;
   const label=meta&&meta[0]?meta[0]:d[1];
   const count=meta&&meta[2]?d[2]:d[2];
   return '<button class="world3d-location" type="button" data-world-subject="'+esc(key)+'"><span class="w3-icon">'+d[0]+'</span><span><b>'+esc(d[1])+'</b><small>'+esc(d[2])+'</small></span><i class="w3-dot"></i></button>';
  }).join('');
  shell.innerHTML=
   '<div class="world3d-heading"><div><h2>Космическая карта</h2><p>Исследуй учебные миры своего класса</p></div><span class="world3d-level">УР. '+level+'</span></div>'+
   '<div class="world3d-stage" role="img" aria-label="Анимированная космическая планета и остров знаний">'+
    '<div class="world3d-nebula a"></div><div class="world3d-nebula b"></div><div class="world3d-orbit"></div><div class="world3d-planet"></div><div class="world3d-moon"></div><div class="world3d-island"></div><div class="world3d-ship">🚀</div>'+
    '<div class="world3d-hud"><span>✦ СИСТЕМА ЗНАНИЙ</span><span>🎓 '+esc(String((typeof grade!=='undefined'&&grade)||5))+' КЛАСС</span></div></div>'+
   '<div class="world3d-progress"><i style="width:'+pct+'%"></i></div><div class="world3d-progress-label"><span>До следующего уровня</span><b>'+ (total%10)+'/10 ответов</b></div>'+
   '<div class="world3d-heading"><div><h2>Выбери планету</h2><p>Каждая планета открывает задания по предмету</p></div></div>'+
   '<div class="world3d-grid">'+cards+'</div>'+
   '<div class="world3d-quest"><span class="w3-quest-icon">🧭</span><div><b>Экспедиция дня</b><p>Пройди короткую серию заданий и пополни свой учебный прогресс.</p></div><button type="button" id="world3dDaily">Начать</button></div>';
  shell.querySelectorAll('[data-world-subject]').forEach(btn=>btn.addEventListener('click',()=>{
   const key=btn.getAttribute('data-world-subject');
   const title=((typeof subjectMeta!=='undefined')&&subjectMeta[key]&&subjectMeta[key][0])||mapNames[key]?.[1]||'Учебный мир';
   if(typeof startQuiz==='function')startQuiz(key,title);
  }));
  const daily=document.getElementById('world3dDaily');
  if(daily)daily.addEventListener('click',()=>{if(typeof startDaily==='function')startDaily();});
  const stage=shell.querySelector('.world3d-stage');
  if(stage&&!stage.dataset.tiltBound){
   stage.dataset.tiltBound='1';
   const tilt=e=>{
    if(window.matchMedia&&window.matchMedia('(prefers-reduced-motion: reduce)').matches)return;
    const rect=stage.getBoundingClientRect(),x=(e.clientX-rect.left)/rect.width-.5,y=(e.clientY-rect.top)/rect.height-.5;
    const planet=stage.querySelector('.world3d-planet');
    if(planet)planet.style.marginLeft=(x*12)+'px';
    stage.style.setProperty('--pointer-x',(x*8)+'px');stage.style.setProperty('--pointer-y',(y*5)+'px');
   };
   stage.addEventListener('pointermove',tilt,{passive:true});
   stage.addEventListener('pointerleave',()=>{const p=stage.querySelector('.world3d-planet');if(p)p.style.marginLeft='0';},{passive:true});
  }
 }
 const original=window.renderWorld;
 if(typeof original==='function'){
  window.renderWorld=function(){original();render();};
 }else if(document.readyState==='loading'){
  document.addEventListener('DOMContentLoaded',render,{once:true});
 }else render();
 window.renderWorld3D=render;
})();