import { chromium } from 'playwright';
import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const root = path.resolve(process.cwd(), 'extracted/znanie3d-android/app/src/main/assets');
const html = path.join(root, 'index.html');
const screens = ['home','school','classes','exams','games','errors','settings','character','curriculum','world','subjects','lessons','rewards','shop','quiz','olymp','glossary','notebook','chat','parent'];
const viewports = [
  {name:'small-android',width:320,height:640},
  {name:'android-compact',width:360,height:800},
  {name:'android-standard',width:390,height:844},
  {name:'android-large',width:432,height:960},
  {name:'tablet-portrait',width:768,height:1024},
  {name:'tablet-landscape',width:1024,height:768},
  {name:'desktop-1366',width:1366,height:768},
  {name:'desktop-1920',width:1920,height:1080}
];
const failures = [];
const runtimeErrors = [];
const browser = await chromium.launch({headless:true});
try {
  for (const viewport of viewports) {
    const context = await browser.newContext({viewport, deviceScaleFactor:1, isMobile:viewport.width<600, hasTouch:viewport.width<600});
    const page = await context.newPage();
    page.on('pageerror', e => runtimeErrors.push(viewport.name+': '+e.message));
    page.on('console', msg => { if(msg.type()==='error') runtimeErrors.push(viewport.name+' console: '+msg.text()); });
    await page.goto(pathToFileURL(html).href, {waitUntil:'load'});
    await page.waitForTimeout(100);
    const results = await page.evaluate(async (screenIds) => {
      const out = {screens:[], overflows:[], badControls:[], missingHandlers:[]};
      const builtins=new Set(['if','for','while','switch','function','alert','confirm','prompt','setTimeout','setInterval','clearTimeout','clearInterval','parseInt','parseFloat','String','Number','Math','Date','JSON','Array','Object','Boolean','RegExp','encodeURIComponent','decodeURIComponent']);
      for (const id of screenIds) {
        try {
          window.show(id);
          await new Promise(resolve => requestAnimationFrame(()=>requestAnimationFrame(resolve)));
          const active = document.querySelectorAll('.screen.active');
          if (active.length!==1 || active[0].id!==id) out.screens.push(id+': wrong active screen; active='+[...active].map(x=>x.id).join(','));
          const main = document.getElementById(id);
          if (!main) out.screens.push(id+': missing element');
          else {
            const rect=main.getBoundingClientRect();
            if (rect.width<=0 || rect.height<=0) out.screens.push(id+': empty layout');
          }
        } catch(e) { out.screens.push(id+': '+e.message); }
        const width=document.documentElement.clientWidth;
        const scrollWidth=document.documentElement.scrollWidth;
        if(scrollWidth>width+2) {
          const offenders=[...document.querySelectorAll('body *')].map(el=>({el,rect:el.getBoundingClientRect()}))
            .filter(x=>x.rect.width>0 && (x.rect.right>width+2 || x.rect.left < -2))
            .sort((a,b)=>b.rect.right-a.rect.right).slice(0,8)
            .map(x=>({tag:x.el.tagName,id:x.el.id,cls:String(x.el.className).slice(0,90),left:Math.round(x.rect.left),right:Math.round(x.rect.right),width:Math.round(x.rect.width)}));
          out.overflows.push({screen:id,viewport:width,scrollWidth,offenders});
        }
        for(const el of document.querySelectorAll('#'+CSS.escape(id)+' button,#'+CSS.escape(id)+' [role="button"],#'+CSS.escape(id)+' a,#'+CSS.escape(id)+' input,#'+CSS.escape(id)+' select,#'+CSS.escape(id)+' textarea')) {
          const r=el.getBoundingClientRect(), style=getComputedStyle(el);
          if(style.display!=='none' && style.visibility!=='hidden' && r.width>0 && r.height>0 && (r.right>width+2 || r.left < -2))
            out.badControls.push({screen:id,tag:el.tagName,id:el.id,cls:String(el.className).slice(0,70),left:Math.round(r.left),right:Math.round(r.right)});
        }
        const names=new Set();
        for(const el of document.querySelectorAll('#'+CSS.escape(id)+' [onclick]')) {
          const code=el.getAttribute('onclick')||'';
          try { new Function(code); } catch(e) { out.missingHandlers.push(id+': invalid onclick: '+code.slice(0,100)); }
          for(const m of code.matchAll(/(?<![.\w$])([A-Za-z_$][\w$]*)\s*\(/g)) names.add(m[1]);
        }
        for(const name of names) if(!builtins.has(name) && typeof window[name]!=='function')
          out.missingHandlers.push(id+': missing function '+name);
      }
      const width=document.documentElement.clientWidth;
      if(width<600) {
        const open=document.querySelector('.menu-open');
        if(open) {
          open.click();
          if(!document.body.classList.contains('drawer-open')) out.screens.push('mobile drawer did not open');
          const close=document.querySelector('.drawer-shade');
          if(close) close.click();
          if(document.body.classList.contains('drawer-open')) out.screens.push('mobile drawer did not close');
        }
      }
      return out;
    }, screens);
    for(const key of ['screens','overflows','badControls','missingHandlers']) {
      if(results[key].length) failures.push({viewport:viewport.name,check:key,details:results[key]});
    }
    await context.close();
  }
} finally { await browser.close(); }
if(runtimeErrors.length) failures.push({check:'runtime-errors',details:runtimeErrors});
if(failures.length) {
  console.error(JSON.stringify(failures,null,2));
  process.exit(1);
}
console.log('UI audit passed: '+screens.length+' screens × '+viewports.length+' viewport sizes; navigation, mobile drawer, inline handlers and horizontal layout checked.');
