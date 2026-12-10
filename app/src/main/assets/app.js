const app=document.getElementById('app');
const homeMarkup=app.innerHTML;
const categories=['Películas','Series','Anime','Documentales','Infantil'];
const savedKey='pegados.savedCategories.v1';
let page='home';
let saved=readSaved();
function readSaved(){try{return JSON.parse(localStorage.getItem(savedKey)||'[]').filter(x=>categories.includes(x));}catch(_){return [];}}
function persist(){localStorage.setItem(savedKey,JSON.stringify(saved));}
function setNav(name){document.querySelectorAll('.bottom-nav button').forEach(b=>b.classList.toggle('active',b.dataset.page===name));}
function categoryCards(items){return '<div class="category-grid">'+items.map(c=>'<button data-category="'+c+'"><span>'+({ 'Películas':'🎬','Series':'📺','Anime':'✦','Documentales':'🌐','Infantil':'🧸'}[c])+'</span><b>'+c+'</b><small>'+(saved.includes(c)?'En tu lista':'Explorar sección')+'</small></button>').join('')+'</div>';}
function loginMarkup(){return '<section class="login-page"><div class="login-brand">PEGADOS</div><div class="login-subtitle">ENTRETENIMIENTO GLOBAL</div><h1>Todo lo que buscas<br><span>está en PEGADOS.</span></h1><p class="intro">Películas, series, anime y mucho más. Tu mundo de entretenimiento comienza aquí.</p><div class="login-divider">—　COMIENZA A DISFRUTAR PEGADOS　—</div><button class="auth-button" data-auth="Google"><b>G</b>Continúa con Google</button><button class="auth-button" data-auth="correo"><b>✉</b>Continúa con tu correo</button><button class="auth-button facebook" data-auth="Facebook"><b>f</b>Continúa con Facebook</button><button class="forgot" data-auth="recuperación">Olvidé mi contraseña</button><p class="auth-message" id="auth-message">Acceso en preparación. No se enviarán datos hasta conectar la autenticación segura.</p></section>';}
function render(name,value){
 page=name;setNav(name);
 if(name==='home'){app.innerHTML=homeMarkup;window.scrollTo(0,0);return;}
 if(name==='login'){app.innerHTML=loginMarkup();window.scrollTo(0,0);return;}
 if(name==='catalog'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / CATÁLOGO</p><h1>Explora tu entretenimiento</h1><p>Elige una categoría para explorar. El catálogo de títulos se habilitará al conectar la fuente de contenido autorizada.</p>'+categoryCards(categories)+'</section>';window.scrollTo(0,0);return;}
 if(name==='category'){const isSaved=saved.includes(value);app.innerHTML='<section class="page"><p class="micro">PEGADOS / '+value.toUpperCase()+'</p><h1>'+value+'</h1><p>Esta sección está preparada. Los títulos y la reproducción aparecerán cuando se conecte el catálogo autorizado.</p><button class="gradient-button" data-save="'+value+'">'+(isSaved?'✓ Guardado en Mi lista':'＋ Guardar sección en Mi lista')+'</button><p><button class="outline-button" data-page="catalog">Volver al catálogo</button></p></section>';window.scrollTo(0,0);return;}
 if(name==='search'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / DESCUBRIR</p><h1>Buscar</h1><input id="query" placeholder="Buscar películas, series, anime..." autocomplete="off" style="width:100%;height:55px;padding:14px;border-radius:12px;background:#181127;color:white;border:1px solid #8060a5"><div id="search-results">'+categoryCards(categories)+'</div><p id="search-note">Busca por categoría. Los títulos estarán disponibles al conectar el catálogo.</p></section>';window.scrollTo(0,0);return;}
 if(name==='list'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / PERSONAL</p><h1>Mi lista</h1><p>Tus secciones guardadas en este dispositivo.</p>'+(saved.length?categoryCards(saved):'<p>Aún no guardaste secciones. Explora el catálogo y pulsa “Guardar sección”.</p>')+'</section>';window.scrollTo(0,0);return;}
 if(name==='plan'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / PLANES</p><h1>Conoce el plan</h1><p>Los planes y precios se publicarán cuando estén definidos.</p></section>';window.scrollTo(0,0);}
}
document.addEventListener('click',e=>{
 const p=e.target.closest('[data-page]');if(p){render(p.dataset.page);return;}
 const c=e.target.closest('[data-category]');if(c){render('category',c.dataset.category);return;}
 const s=e.target.closest('[data-save]');if(s){const v=s.dataset.save;saved=saved.includes(v)?saved.filter(x=>x!==v):[...saved,v];persist();render('category',v);return;}
 const a=e.target.closest('[data-auth]');if(a){const m=document.getElementById('auth-message');if(m)m.textContent='El acceso con '+a.dataset.auth+' todavía no está conectado. No se enviaron datos ni se inició sesión.';}
});
document.addEventListener('input',e=>{
 if(e.target.id==='query'){const q=e.target.value.trim().toLocaleLowerCase('es');const hits=categories.filter(c=>c.toLocaleLowerCase('es').includes(q));const target=document.getElementById('search-results');if(target)target.innerHTML=categoryCards(q?hits:categories);const note=document.getElementById('search-note');if(note)note.textContent=q?(hits.length?'Categorías encontradas. Los títulos requieren conectar el catálogo.':'No encontramos una categoría con ese nombre.'):'Busca por categoría. Los títulos estarán disponibles al conectar el catálogo.';}
});
