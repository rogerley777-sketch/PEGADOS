const notice=document.getElementById('notice');
let noticeTimer;
function showNotice(message){
  notice.textContent=message;
  notice.classList.add('show');
  clearTimeout(noticeTimer);
  noticeTimer=setTimeout(()=>notice.classList.remove('show'),3200);
}
document.querySelectorAll('[data-category]').forEach(button=>{
  button.addEventListener('click',()=>showNotice('Categoría '+button.dataset.category+': el catálogo todavía no está conectado.'));
});
document.getElementById('google')?.addEventListener('click',()=>showNotice('Inicio con Google: falta conectar la autenticación segura.'));
document.getElementById('email')?.addEventListener('click',()=>showNotice('Acceso por correo: falta conectar el servicio de cuentas.'));
document.getElementById('forgot')?.addEventListener('click',()=>showNotice('Recuperación de contraseña: primero debe conectarse el servicio de cuentas.'));