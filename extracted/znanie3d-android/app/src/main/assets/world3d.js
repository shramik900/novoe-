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
 function initWorld3DScene(stage){
  if(!stage||stage.dataset.webglInit)return;
  stage.dataset.webglInit='1';
  const canvas=document.createElement('canvas');
  canvas.className='world3d-canvas';
  canvas.setAttribute('aria-label','Вращающаяся трёхмерная планета');
  stage.prepend(canvas);
  const gl=canvas.getContext('webgl',{alpha:true,antialias:true,powerPreference:'low-power'});
  if(!gl){stage.dataset.webglFallback='1';return;}
  const vertex='attribute vec3 aPosition; uniform float uAngle; uniform vec3 uOffset; uniform float uScale; varying vec3 vSurface; varying vec3 vNormal; void main(){float c=cos(uAngle),s=sin(uAngle);vec3 p=vec3(aPosition.x*c-aPosition.z*s,aPosition.y,aPosition.x*s+aPosition.z*c)*uScale;vSurface=p;vNormal=normalize(vec3(aPosition.x*c-aPosition.z*s,aPosition.y,aPosition.x*s+aPosition.z*c));p+=uOffset;gl_Position=vec4(p.x*1.55,p.y*1.55,p.z,3.15+p.z);}';
  const fragment='precision mediump float; varying vec3 vSurface; varying vec3 vNormal; uniform float uMoon; void main(){vec3 n=normalize(vNormal);float light=max(dot(n,normalize(vec3(-0.45,0.65,0.9))),0.0);float a=sin(vSurface.x*13.0+sin(vSurface.y*8.0))*cos(vSurface.z*12.0+vSurface.x*4.0);float b=sin(vSurface.y*19.0+vSurface.z*9.0)*cos(vSurface.x*17.0);float land=step(0.23,a+0.38*b);vec3 ocean=mix(vec3(0.035,0.22,0.43),vec3(0.10,0.58,0.72),max(0.0,n.y*0.5+0.25));vec3 earth=mix(vec3(0.08,0.34,0.23),vec3(0.42,0.72,0.40),max(0.0,n.y*0.5+0.25));vec3 col=mix(ocean,earth,land);if(uMoon>0.5)col=vec3(0.65,0.66,0.82);float rim=pow(1.0-max(dot(n,vec3(0.0,0.0,1.0)),0.0),2.2);col+=vec3(0.13,0.35,0.62)*rim;col*=0.35+0.85*light;gl_FragColor=vec4(col,1.0);}';
  function shader(type,source){const sh=gl.createShader(type);gl.shaderSource(sh,source);gl.compileShader(sh);if(!gl.getShaderParameter(sh,gl.COMPILE_STATUS))throw new Error(gl.getShaderInfoLog(sh)||'shader compile failed');return sh;}
  let program;
  try{program=gl.createProgram();gl.attachShader(program,shader(gl.VERTEX_SHADER,vertex));gl.attachShader(program,shader(gl.FRAGMENT_SHADER,fragment));gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw new Error('program link failed');}
  catch(err){stage.dataset.webglFallback='1';return;}
  const verts=[],indices=[],lat=28,lon=40;
  for(let y=0;y<=lat;y++){const v=y/lat*Math.PI;for(let x=0;x<=lon;x++){const u=x/lon*Math.PI*2;verts.push(Math.sin(v)*Math.cos(u),Math.cos(v),Math.sin(v)*Math.sin(u));}}
  for(let y=0;y<lat;y++)for(let x=0;x<lon;x++){const a=y*(lon+1)+x,b=a+lon+1;indices.push(a,b,a+1,b,b+1,a+1);}
  const vb=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(verts),gl.STATIC_DRAW);
  const ib=gl.createBuffer();gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,new Uint16Array(indices),gl.STATIC_DRAW);
  const loc={pos:gl.getAttribLocation(program,'aPosition'),angle:gl.getUniformLocation(program,'uAngle'),offset:gl.getUniformLocation(program,'uOffset'),scale:gl.getUniformLocation(program,'uScale'),moon:gl.getUniformLocation(program,'uMoon')};
  let spin=0,frame=0,paused=false;
  const reduced=window.matchMedia&&window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  function size(){const d=Math.min(window.devicePixelRatio||1,1.6),w=Math.max(1,Math.floor(stage.clientWidth*d)),h=Math.max(1,Math.floor(stage.clientHeight*d));if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h;gl.viewport(0,0,w,h);}}
  function draw(){
   if(paused||!document.body.contains(canvas))return;
   size();gl.clearColor(0,0,0,0);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);gl.enable(gl.DEPTH_TEST);gl.disable(gl.CULL_FACE);gl.useProgram(program);
   gl.bindBuffer(gl.ARRAY_BUFFER,vb);gl.enableVertexAttribArray(loc.pos);gl.vertexAttribPointer(loc.pos,3,gl.FLOAT,false,0,0);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,ib);
   if(!reduced)spin+=0.003;
   gl.uniform1f(loc.angle,spin);gl.uniform3f(loc.offset,-0.10,0.02,-0.12);gl.uniform1f(loc.scale,0.92);gl.uniform1f(loc.moon,0);gl.drawElements(gl.TRIANGLES,indices.length,gl.UNSIGNED_SHORT,0);
   const a=spin*1.7+1.1;gl.uniform1f(loc.angle,-spin*1.2);gl.uniform3f(loc.offset,Math.cos(a)*1.48,Math.sin(a)*0.55,-0.5);gl.uniform1f(loc.scale,0.17);gl.uniform1f(loc.moon,1);gl.drawElements(gl.TRIANGLES,indices.length,gl.UNSIGNED_SHORT,0);
   frame=requestAnimationFrame(draw);
  }
  function visibility(){paused=document.hidden;if(!paused){cancelAnimationFrame(frame);frame=requestAnimationFrame(draw);}else cancelAnimationFrame(frame);}
  document.addEventListener('visibilitychange',visibility);
  stage.classList.add('has-webgl');frame=requestAnimationFrame(draw);
 }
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
  initWorld3DScene(stage);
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