const app=document.getElementById('app');
const homeMarkup=app.innerHTML;
const categories=['Películas','Series','Anime','Documentales','Infantil'];
let page='home';
function setNav(name){document.querySelectorAll('.bottom-nav button').forEach(b=>b.classList.toggle('active',b.dataset.page===name));}
function loginMarkup(){return '<section class="login-page"><div class="login-brand">PEGADOS</div><div class="login-subtitle">ENTRETENIMIENTO GLOBAL</div><h1>Todo lo que buscas<br><span>está en PEGADOS.</span></h1><p class="intro">Películas, series, anime y mucho más. Tu mundo de entretenimiento comienza aquí.</p><div class="login-divider">—　COMIENZA A DISFRUTAR PEGADOS　—</div><button class="auth-button" data-auth="Google"><b>G</b>Continúa con Google</button><button class="auth-button" data-auth="correo"><b>✉</b>Continúa con tu correo</button><button class="auth-button facebook" data-auth="Facebook"><b>f</b>Continúa con Facebook</button><button class="forgot" data-auth="recuperación">Olvidé mi contraseña</button><p class="auth-message" id="auth-message">Acceso en preparación. Google y Facebook se activarán al conectar la autenticación segura.</p></section>';}
function render(name,value){
 page=name;setNav(name);
 if(name==='home'){app.innerHTML=homeMarkup;window.scrollTo(0,0);return;}
 if(name==='login'){app.innerHTML=loginMarkup();window.scrollTo(0,0);return;}
 if(name==='catalog'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / CATÁLOGO</p><h1>Explora tu entretenimiento</h1><p>Elige una categoría para continuar.</p><div class="category-grid">'+categories.map(c=>'<button data-category="'+c+'">'+c+'</button>').join('')+'</div><p>El catálogo y las carátulas se mostrarán cuando se conecte la fuente autorizada.</p></section>';window.scrollTo(0,0);return;}
 if(name==='category'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / '+value.toUpperCase()+'</p><h1>'+value+'</h1><p>Esta sección está preparada. Los títulos aparecerán al conectar el catálogo autorizado.</p><button class="gradient-button" data-page="catalog">Volver al catálogo →</button></section>';window.scrollTo(0,0);return;}
 if(name==='search'){app.innerHTML='<section class="page"><p class="micro">ENCUENTRA TU HISTORIA</p><h1>Buscar</h1><input id="query" placeholder="Buscar películas, series, anime..." style="width:100%;height:55px;padding:14px;border-radius:12px;background:#181127;color:white;border:1px solid #8060a5"><p id="search-note">La búsqueda funcionará al conectar el catálogo.</p></section>';window.scrollTo(0,0);return;}
 if(name==='list'||name==='plan'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / '+(name==='plan'?'PLAN':'MI LISTA')+'</p><h1>'+(name==='plan'?'Conoce el plan':'Mi lista')+'</h1><p>'+(name==='plan'?'Los planes y precios se publicarán cuando estén definidos.':'Tus favoritos aparecerán aquí cuando el catálogo y las cuentas estén conectados.')+'</p></section>';window.scrollTo(0,0);}
}
document.addEventListener('click',e=>{
 const p=e.target.closest('[data-page]');
 if(p){render(p.dataset.page);return;}
 const c=e.target.closest('[data-category]');
 if(c){render('category',c.dataset.category);return;}
 const a=e.target.closest('[data-auth]');
 if(a){const m=document.getElementById('auth-message');if(m)m.textContent='El acceso con '+a.dataset.auth+' todavía no está conectado. No se enviaron datos ni se inició sesión.';}
});
document.addEventListener('input',e=>{if(e.target.id==='query'){const n=document.getElementById('search-note');if(n)n.textContent=e.target.value?'No hay catálogo conectado para buscar todavía.':'La búsqueda funcionará al conectar el catálogo.';}});
