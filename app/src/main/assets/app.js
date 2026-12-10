const notice=document.getElementById('notice');
document.getElementById('google')?.addEventListener('click',()=>{notice.textContent='Inicio con Google: falta configurar la autenticación segura.';});
document.getElementById('email')?.addEventListener('click',()=>{notice.textContent='Acceso por correo: falta conectar el servicio de cuentas.';});
document.getElementById('forgot')?.addEventListener('click',()=>{notice.textContent='Recuperación: primero debe estar conectado el servicio de correo.';});