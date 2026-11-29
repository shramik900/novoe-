import { chromium } from 'playwright';
import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const root = path.resolve(process.cwd(), 'extracted/znanie3d-android/app/src/main/assets');
const html = path.join(root, 'index.html');
const screens = ['home','school','classes','exams','games','errors','settings','character','curriculum','world','subjects','lessons','rewards','shop','quiz','olymp','ticketCatalog','competitionSubjectPage','glossary','notebook','chat','parent'];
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
      const bankAudit=typeof window.validateQuestionBanks==='function'?window.validateQuestionBanks():null;
      if(!bankAudit) out.screens.push('question bank validator is not available');
      else {
        out.bankAudit={total:bankAudit.total,structuralErrors:bankAudit.issues.length,possibleExactDuplicates:bankAudit.duplicates.length,issueDetails:bankAudit.issues,duplicateDetails:bankAudit.duplicates};
        if(bankAudit.issues.length) out.screens.push('question bank structural errors: '+bankAudit.issues.length);
      }
      window.prompt=()=> '1234'; window.alert=()=>{}; window.confirm=()=>true;
      const viewportWidth=document.documentElement.clientWidth;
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
            .filter(x=>!x.el.classList.contains('drawer-shade') && !x.el.closest('.side-drawer') && x.rect.width>0 && (x.rect.right>width+2 || x.rect.left < -2))
            .sort((a,b)=>b.rect.right-a.rect.right).slice(0,8)
            .map(x=>({tag:x.el.tagName,id:x.el.id,cls:String(x.el.className).slice(0,90),left:Math.round(x.rect.left),right:Math.round(x.rect.right),width:Math.round(x.rect.width)}));
          if(offenders.length) out.overflows.push({screen:id,viewport:width,innerWidth:window.innerWidth,visualWidth:window.visualViewport?.width,bodyWidth:Math.round(document.body.getBoundingClientRect().width),mainWidth:Math.round(document.querySelector('main')?.getBoundingClientRect().width||0),scrollWidth,offenders});
        }
        for(const el of document.querySelectorAll('#'+CSS.escape(id)+' button,#'+CSS.escape(id)+' [role="button"],#'+CSS.escape(id)+' a,#'+CSS.escape(id)+' input,#'+CSS.escape(id)+' select,#'+CSS.escape(id)+' textarea')) {
          const r=el.getBoundingClientRect(), style=getComputedStyle(el);
          if(style.display!=='none' && style.visibility!=='hidden' && r.width>0 && r.height>0 && (r.right>width+2 || r.left < -2))
            out.badControls.push({screen:id,tag:el.tagName,id:el.id,cls:String(el.className).slice(0,70),left:Math.round(r.left),right:Math.round(r.right)});
        }
        const names=new Set();
        for(const el of document.querySelectorAll('#'+CSS.escape(id)+' [onclick],#'+CSS.escape(id)+' [onchange],#'+CSS.escape(id)+' [oninput],#'+CSS.escape(id)+' [onsubmit],#'+CSS.escape(id)+' [ondragstart],#'+CSS.escape(id)+' [ondragover],#'+CSS.escape(id)+' [ondrop]')) {
          const code=el.getAttribute('onclick')||'';
          for(const attr of [...el.attributes].filter(a=>/^on/i.test(a.name))) { try { new Function(attr.value); } catch(e) { out.missingHandlers.push(id+': invalid '+attr.name+': '+attr.value.slice(0,100)); } }
          for(const m of code.matchAll(/(?<![.\w$])([A-Za-z_$][\w$]*)\s*\(/g)) names.add(m[1]);
        }
        for(const name of names) if(!builtins.has(name) && typeof window[name]!=='function')
          out.missingHandlers.push(id+': missing function '+name);
      }
      if(document.body.classList.contains('parent-locked')) window.exitParentMode();
      // Exercise the real drawer and bottom navigation links, not just direct screen switching.
      for(const link of document.querySelectorAll('.drawer-link')) {
        const match=(link.getAttribute('onclick')||'').match(/drawerGo\(['"]([^'"]+)['"]\)/);
        if(!match) { out.screens.push('drawer link has no destination'); continue; }
        if(viewportWidth<600) document.querySelector('.menu-open')?.click();
        link.click();
        const active=document.querySelector('.screen.active');
        if(!active || active.id!==match[1]) out.screens.push('drawer navigation failed: '+match[1]);
        if(viewportWidth<600 && document.body.classList.contains('drawer-open')) out.screens.push('drawer did not close after navigation');
      }
      if(document.body.classList.contains('parent-locked')) window.exitParentMode();
      for(const link of document.querySelectorAll('.main-nav [data-page]')) {
        link.click();
        const active=document.querySelector('.screen.active');
        if(!active || active.id!==link.dataset.page) out.screens.push('bottom navigation failed: '+link.dataset.page);
      }
      // Exercise a real quiz answer and progression using an isolated browser profile.
      try {
        window.alert=()=>{};
        window.confirm=()=>true;
        window.startQuiz('math','Математика');
        const choice=document.querySelector('#answers .choice');
        if(!choice) out.screens.push('quiz did not render answer choices');
        else {
          choice.click();
          if(!document.querySelector('#feedback')?.textContent.trim()) out.screens.push('quiz answer did not produce feedback');
          if(document.querySelectorAll('#answers .choice:not(:disabled)').length) out.screens.push('quiz choices were not locked after answer');
          document.querySelector('#next')?.click();
          if(!document.querySelector('#question')?.textContent.trim()) out.screens.push('quiz next action did not keep question view');
        }
      } catch(e) { out.screens.push('quiz interaction: '+e.message); }
      // Exercise the syllabus selector and ensure its class heading/topics stay in sync.
      try {
        const previousGrade=document.querySelector('#gradeSelect')?.value||'1';
        window.renderCurriculum();
        window.show('curriculum');
        window.changeSyllabusGrade('5');
        if(document.querySelector('#syllabusGrade')?.value!=='5') out.screens.push('syllabus grade selector did not update to grade 5');
        if(!document.querySelector('#curriculumContent')?.textContent.includes('5 класс')) out.screens.push('syllabus heading did not refresh for grade 5');
        if(!document.querySelector('#syllabusTopics .syllabus-topic')) out.screens.push('syllabus topics did not render');
        window.changeSyllabusGrade('11');
        if(document.querySelector('#syllabusGrade')?.value!=='11') out.screens.push('syllabus grade selector did not update to grade 11');
        window.changeGrade(previousGrade);
      } catch(e) { out.screens.push('syllabus interaction: '+e.message); }
      // Exercise school and olympiad ticket catalog navigation and the 20-question lock.
      try {
        window.openTicketCatalog('math','school');
        const tiles=document.querySelectorAll('#ticketGrid button');
        if(tiles.length!==1000) out.screens.push('ticket catalog did not render 1000 ticket slots');
        const mathCount=window.qsFor('math').length;
        if(mathCount<20 && tiles[0] && !tiles[0].disabled) out.screens.push('incomplete school ticket was not locked');
        if(mathCount<20) {
          window.startTicket(0,'math');
          if(document.querySelector('#ticketCatalog')?.classList.contains('active')===false) out.screens.push('incomplete ticket unexpectedly opened');
        }
        window.show('olymp');
        window.renderOlympiadCatalog();
        window.showCompetitionSubjects('zainsk-school');
        if(!document.querySelector('#competitionSubjectList')?.textContent.includes('Математика')) out.screens.push('olympiad subject list did not render');
        window.openTicketCatalog('math','olympiad','zainsk-school');
        if(!document.querySelector('#ticketCatalogTitle')?.textContent.includes('Олимпиадные билеты')) out.screens.push('olympiad ticket catalog title is incorrect');
        window.show('home');
      } catch(e) { out.screens.push('ticket catalog interaction: '+e.message); }
      // Exercise the full-screen draft: question preview, text persistence, eraser mode and cleanup on ticket exit.
      try {
        window.startQuiz('math','UI audit draft');
        window.openQuestionDraft();
        const qText=document.querySelector('#question')?.textContent||'';
        if(document.querySelector('#draftQuestionPreview b')?.textContent!==qText) out.screens.push('draft does not show the current question');
        const draft=document.querySelector('#questionDraft');
        draft.value='audit scratch note';
        window.saveQuestionDraft();
        const key=window.questionDraftKey();
        if(JSON.parse(localStorage.getItem(key)||'null')!=='audit scratch note') out.screens.push('draft text was not saved');
        window.setQuestionInkMode('erase');
        if(!document.querySelector('#inkEraserBtn')?.classList.contains('active')) out.screens.push('draft eraser mode did not activate');
        window.minimizeQuestionDraft();
        draft.value='';
        window.renderQ();
        window.openQuestionDraft();
        if(draft.value!=='audit scratch note') out.screens.push('draft text did not restore after reopening');
        const sessionPrefix=key.replace(/_[0-9]+$/,'_');
        localStorage.setItem(sessionPrefix+'1',JSON.stringify('second question note'));
        localStorage.setItem(sessionPrefix+'1_ink',JSON.stringify([{points:[[0.1,0.1]],mode:'pen'}]));
        window.show('home');
        if(Object.keys(localStorage).some(k=>k.startsWith(sessionPrefix))) out.screens.push('draft data remained after leaving the ticket');
      } catch(e) { out.screens.push('draft interaction: '+e.message); }
      // Check generated lab controls too; these are built dynamically after the first page load.
      try {
        for(const key of ['math','rus','phys','chem','hist','info']) {
          window.startQuiz(key,key);
          window.startInteractiveLab();
          for(const el of document.querySelectorAll('#interactiveLab [onclick],#interactiveLab [onchange],#interactiveLab [oninput],#interactiveLab [onsubmit],#interactiveLab [ondragstart],#interactiveLab [ondragover],#interactiveLab [ondrop]')) {
            for(const attr of [...el.attributes].filter(a=>/^on/i.test(a.name))) { try { new Function(attr.value); } catch(e) { out.missingHandlers.push('lab '+key+': invalid '+attr.name+' '+attr.value.slice(0,100)); } }
          }
        }
      } catch(e) { out.screens.push('interactive lab rendering: '+e.message); }
      if(viewportWidth<600) {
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
    if(viewport.name==='small-android' && results.bankAudit) console.log('Question bank audit: '+JSON.stringify(results.bankAudit));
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
