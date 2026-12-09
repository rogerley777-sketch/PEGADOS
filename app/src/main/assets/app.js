const notice=document.getElementById('notice');
const google=document.getElementById('google');
const email=document.getElementById('email');
google?.addEventListener('click',()=>{
  notice.textContent='Inicio con Google: falta conectar las credenciales OAuth seguras.';
});
email?.addEventListener('click',()=>{
  notice.textContent='Acceso por correo: el servicio de cuentas aún no está conectado.';
});
