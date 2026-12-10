const app=document.getElementById('app');
const authModal=document.getElementById('auth-modal');
const authNote=document.getElementById('auth-note');
const categoryNames=['Películas','Series','Anime','Documentales','Infantil'];
const categoryIcons={'Películas':'🎬','Series':'📺','Anime':'✦','Documentales':'🌐','Infantil':'🧸'};
let currentPage='inicio';
function setActive(page){document.querySelectorAll('.nav-item').forEach(b=>b.classList.toggle('active',b.dataset.page===page));}
function pageShell(kicker,title,description,content=''){
 return '<section class="section page-section"><p class="eyebrow">'+kicker+'</p><h2>'+title+'</h2><p class="hero-description">'+description+'</p>'+content+'</section>';
}
function emptyState(title,description){
 return '<div class="empty-catalog"><span class="spark">✦</span><h3>'+title+'</h3><p>'+description+'</p><button class="text-button" data-page="inicio">Volver al inicio <span>→</span></button></div>';
}
function renderPage(page,category){
 currentPage=page;
 setActive(page);
 if(page==='inicio'){location.hash='inicio';app.innerHTML=homeMarkup;return;}
 if(page==='categoria'){
  location.hash='categoria';
  app.innerHTML=pageShell('EXPLORA',categoryIcons[category]+' '+category,'Aquí encontrarás el contenido de esta categoría cuando se conecte el catálogo autorizado.',emptyState('Aún no hay títulos disponibles','La sección está preparada. Falta conectar las películas y sus carátulas.'));
  return;
 }
 if(page==='catalogo'){
  location.hash='catalogo';
  app.innerHTML=pageShell('TODO PEGADOS','Catálogo','Explora las categorías de entretenimiento.', '<div class="category-grid">'+categoryNames.map(n=>'<button class="category-card" data-category="'+n+'"><span>'+categoryIcons[n]+'</span><strong>'+n+'</strong><small>Entrar a la sección</small></button>').join('')+'</div><div style="height:20px"></div>'+emptyState('El catálogo se está preparando','Los títulos se mostrarán aquí cuando se conecte la fuente autorizada.'));
  return;
 }
 if(page==='buscar'){
  location.hash='buscar';
  app.innerHTML=pageShell('ENCUENTRA TU HISTORIA','Buscar','Busca en el catálogo de PEGADOS.', '<input id="search-input" type="search" placeholder="Buscar películas, series o anime..." style="width:100%;height:52px;border:1px solid #ffffff25;border-radius:12px;background:#17171f;color:white;padding:0 15px;font-size:15px"><div id="search-results" style="margin-top:18px">'+emptyState('Búsqueda lista','Cuando conectemos el catálogo, podrás encontrar títulos por nombre.').replace('data-page="inicio"','data-page="inicio"')+'</div>');
  return;
 }
 if(page==='lista'){
  location.hash='lista';
  app.innerHTML=pageShell('TU ESPACIO','Mi lista','Guarda aquí lo que quieras ver después.',emptyState('Tu lista está vacía','Inicia sesión y guarda tus títulos favoritos cuando el catálogo esté conectado.'));
 }
}
const homeMarkup=app.innerHTML;
document.addEventListener('click',event=>{
 const category=event.target.closest('[data-category]');
 if(category){renderPage('categoria',category.dataset.category);return;}
 const page=event.target.closest('[data-page]');
 if(page){renderPage(page.dataset.page);return;}
});
document.querySelector('.brand')?.addEventListener('click',()=>renderPage('inicio'));
document.getElementById('open-login')?.addEventListener('click',()=>{authModal.hidden=false;});
document.getElementById('close-login')?.addEventListener('click',()=>{authModal.hidden=true;});
authModal?.addEventListener('click',e=>{if(e.target===authModal)authModal.hidden=true;});
document.getElementById('google-login')?.addEventListener('click',()=>{authNote.textContent='Google todavía no está conectado. Falta configurar el proveedor OAuth y las credenciales seguras.';});
document.getElementById('email-form')?.addEventListener('submit',e=>{
 e.preventDefault();
 authNote.textContent='Formulario preparado. El registro real estará disponible cuando conectemos el servicio seguro de cuentas.';
});
document.getElementById('forgot-password')?.addEventListener('click',()=>{authNote.textContent='La recuperación por correo requiere conectar el servicio de autenticación.';});
document.addEventListener('input',e=>{
 if(e.target.id==='search-input'){
  const results=document.getElementById('search-results');
  if(results)results.innerHTML=emptyState(e.target.value.trim()?'No encontramos títulos todavía':'Búsqueda lista',e.target.value.trim()?'El catálogo aún no está conectado; tu búsqueda funcionará cuando haya títulos disponibles.':'Cuando conectemos el catálogo, podrás encontrar títulos por nombre.');
 }
});
