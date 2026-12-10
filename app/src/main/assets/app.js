const app=document.getElementById('app');
const homeMarkup=app.innerHTML;
const categories=['Películas','Series','Anime','Documentales','Infantil'];

const editorial=[
 {title:"Horizonte de cristal",type:"Películas",tag:"ARTE CONCEPTUAL",desc:"Una travesía visual por mundos que todavía esperan ser descubiertos."},
 {title:"Ecos de otro mundo",type:"Series",tag:"COLECCIÓN EDITORIAL",desc:"Cada historia abre una puerta. Cada episodio, un nuevo universo."},
 {title:"La última frontera",type:"Anime",tag:"UNIVERSO ANIME",desc:"Imaginación, energía y aventura en una identidad creada para PEGADOS."},
 {title:"Planeta vivo",type:"Documentales",tag:"HISTORIAS REALES",desc:"Una ventana visual a la belleza y los misterios de nuestro planeta."}
];
const art={"Películas":"assets/poster-cinema.svg","Series":"assets/poster-series.svg","Anime":"assets/poster-anime.svg","Documentales":"assets/poster-docs.svg","Infantil":"assets/poster-kids.svg"};
function editorialCards(){return '<div class="title-grid">'+editorial.map((x,i)=>'<button class="title-card" data-title="'+i+'"><img src="'+art[x.type]+'" alt=""><span class="title-tag">'+x.tag+'</span><b>'+x.title+'</b><small>'+x.type+' · CONCEPTO VISUAL</small></button>').join('')+'</div>';}
function titleMarkup(i){const x=editorial[i];return '<section class="detail-page"><button class="detail-back" data-page="catalog">← VOLVER AL CATÁLOGO</button><div class="detail-art"><img src="'+art[x.type]+'" alt=""></div><div class="detail-copy"><p class="micro">'+x.tag+'</p><h1>'+x.title+'</h1><div class="detail-meta"><span>PEGADOS ORIGINAL</span><span>ARTE CONCEPTUAL</span><span>TE</span></div><p>'+x.desc+'</p><div class="concept-note">PIEZA CONCEPTUAL · NO DISPONIBLE PARA REPRODUCCIÓN</div><button class="gradient-button" data-page="catalog">EXPLORAR CATÁLOGO</button></div></section>';}

const savedKey='pegados.savedCategories.v1';
let page='home';
let saved=readSaved();
function readSaved(){try{return JSON.parse(localStorage.getItem(savedKey)||'[]').filter(x=>categories.includes(x));}catch(_){return [];}}
function persist(){localStorage.setItem(savedKey,JSON.stringify(saved));}
function setNav(name){document.querySelectorAll('.bottom-nav button').forEach(b=>b.classList.toggle('active',b.dataset.page===name));}
function pageTop(){window.scrollTo(0,0);document.documentElement.scrollTop=0;document.body.scrollTop=0;}
function categoryCards(items){const cls={'Películas':'category-movies','Series':'category-series','Anime':'category-anime','Documentales':'category-docs','Infantil':'category-kids'};const meta={'Películas':'01 / GRAN PANTALLA','Series':'02 / MARATONES','Anime':'03 / OTROS MUNDOS','Documentales':'04 / VIDA REAL','Infantil':'05 / EN FAMILIA'};return '<div class="category-grid">'+items.map(c=>'<button class="category '+cls[c]+'" data-category="'+c+'"><small>'+meta[c]+'</small><b>'+c+'</b><span>'+(saved.includes(c)?'Guardado en tu lista':'Descubre esta sección')+'</span><i>↗</i></button>').join('')+'</div>';}
function loginMarkup(){return '<section class="login-page"><div class="login-brand">PEGADOS</div><div class="login-subtitle">CUPORA COMPANY</div><h1>Tu entretenimiento.<br><span>Tu espacio.</span></h1><p class="intro">Estamos preparando tu acceso seguro a PEGADOS.</p><div class="login-panel"><div class="lock">✦</div><strong>Tu cuenta estará protegida</strong><p>El registro y el inicio de sesión se habilitarán al conectar el servicio de autenticación. No solicitamos ni enviamos datos mientras esta conexión no esté lista.</p></div><button class="outline-button login-back" data-page="home">Volver al inicio</button></section>';}
function render(name,value){
 page=name;setNav(name);
 if(name==='home'){app.innerHTML=homeMarkup;pageTop();return;}
 if(name==='login'){app.innerHTML=loginMarkup();window.scrollTo(0,0);return;}
 if(name==='catalog'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / CATÁLOGO</p><h1>Explora tu entretenimiento</h1><p>Conceptos visuales de la identidad PEGADOS. No son títulos disponibles para reproducción.</p>'+editorialCards()+'<h2 class="catalog-subhead">Explora por universo</h2>'+categoryCards(categories)+'</section>';window.scrollTo(0,0);return;}
 if(name==='title'){app.innerHTML=titleMarkup(value);window.scrollTo(0,0);return;}
 if(name==='category'){const isSaved=saved.includes(value);const matches=editorial.map((x,i)=>({...x,index:i})).filter(x=>x.type===value);app.innerHTML='<section class="page"><p class="micro">PEGADOS / '+value.toUpperCase()+'</p><h1>'+value+'</h1><p>Explora el universo visual de esta sección. Las piezas son conceptos de diseño; el catálogo comercial se añadirá con sus licencias.</p><button class="gradient-button" data-save="'+value+'">'+(isSaved?'✓ Guardado en Mi lista':'＋ Guardar sección en Mi lista')+'</button>'+(matches.length?'<div class="title-grid">'+matches.map(x=>'<button class="title-card" data-title="'+x.index+'"><img src="'+art[x.type]+'" alt=""><span class="title-tag">ARTE CONCEPTUAL</span><b>'+x.title+'</b><small>NO DISPONIBLE PARA REPRODUCCIÓN</small></button>').join('')+'</div>':'<div class="category-empty"><b>Estamos preparando esta colección.</b><span>El arte y los títulos de esta sección se incorporarán en la siguiente etapa.</span></div>')+'<p><button class="outline-button" data-page="catalog">Volver al catálogo</button></p></section>';window.scrollTo(0,0);return;}
 if(name==='search'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / DESCUBRIR</p><h1>Buscar</h1><input id="query" placeholder="Buscar películas, series, anime..." autocomplete="off" style="width:100%;height:55px;padding:14px;border-radius:12px;background:#181127;color:white;border:1px solid #8060a5"><div id="search-results">'+categoryCards(categories)+'</div><p id="search-note">Busca por categoría. Los títulos estarán disponibles al conectar el catálogo.</p></section>';window.scrollTo(0,0);return;}
 if(name==='list'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / PERSONAL</p><h1>Mi lista</h1><p>Tus secciones guardadas en este dispositivo.</p>'+(saved.length?categoryCards(saved):'<p>Aún no guardaste secciones. Explora el catálogo y pulsa “Guardar sección”.</p>')+'</section>';window.scrollTo(0,0);return;}
 if(name==='plan'){app.innerHTML='<section class="page"><p class="micro">PEGADOS / PLANES</p><h1>Conoce el plan</h1><p>Los planes y precios se publicarán cuando estén definidos.</p></section>';window.scrollTo(0,0);}
}
document.addEventListener('click',e=>{
 const p=e.target.closest('[data-page]');if(p){render(p.dataset.page);return;}
 const t=e.target.closest('[data-title]');if(t){render('title',Number(t.dataset.title));return;}
 const c=e.target.closest('[data-category]');if(c){render('category',c.dataset.category);return;}
 const s=e.target.closest('[data-save]');if(s){const v=s.dataset.save;saved=saved.includes(v)?saved.filter(x=>x!==v):[...saved,v];persist();render('category',v);return;}
 const a=e.target.closest('[data-auth]');if(a){const m=document.getElementById('auth-message');if(m)m.textContent='El acceso con '+a.dataset.auth+' todavía no está conectado. No se enviaron datos ni se inició sesión.';}
});
document.addEventListener('input',e=>{
 if(e.target.id==='query'){const q=e.target.value.trim().toLocaleLowerCase('es');const hits=categories.filter(c=>c.toLocaleLowerCase('es').includes(q));const titles=editorial.map((x,i)=>({...x,index:i})).filter(x=>(x.title+' '+x.type).toLocaleLowerCase('es').includes(q));const target=document.getElementById('search-results');if(target)target.innerHTML=q?((titles.length?'<div class="title-grid">'+titles.map(x=>'<button class="title-card" data-title="'+x.index+'"><img src="'+art[x.type]+'" alt=""><b>'+x.title+'</b><small>'+x.type+' · CONCEPTO VISUAL</small></button>').join('')+'</div>':'')+(hits.length?categoryCards(hits):'')):(categoryCards(categories)+editorialCards());const note=document.getElementById('search-note');if(note)note.textContent=q?(titles.length||hits.length?'Resultados conceptuales. No son títulos disponibles para reproducción.':'No encontramos coincidencias.'):'Busca categorías o explora las piezas conceptuales. Los títulos comerciales se añadirán con sus licencias.';}
});
