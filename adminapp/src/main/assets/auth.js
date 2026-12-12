(function(){
const URL='https://yfmapfvwyiatxsknaliu.supabase.co',KEY='sb_publishable_-Ps1r1ZGiJ1r7LIqOPlj4g_UdjmgIcL';
const sb=window.supabase.createClient(URL,KEY,{auth:{flowType:'pkce',persistSession:true,autoRefreshToken:true,detectSessionInUrl:false}});
window.PEGADOS_SUPABASE=sb;
window.handleNativeOAuthCallback=async function(payload){if(payload&&payload.error){error.textContent=payload.error;return}if(payload&&payload.code){const {data,error:e}=await sb.auth.exchangeCodeForSession(payload.code);if(e){error.textContent='No se pudo completar el acceso: '+e.message;return}await check(data.session);return}if(payload&&payload.access_token&&payload.refresh_token){const {data,error:e}=await sb.auth.setSession({access_token:payload.access_token,refresh_token:payload.refresh_token});if(e){error.textContent='No se pudo completar el acceso: '+e.message;return}await check(data.session);return}error.textContent='Google no devolvió el código de autorización.';};
const gate=document.getElementById('auth-gate'),shell=document.getElementById('admin-shell'),error=document.getElementById('auth-error');
async function check(session){
 if(!session){shell.hidden=true;gate.hidden=false;return}
 const {data,error:err}=await sb.from('pegados_admins').select('role').eq('user_id',session.user.id).maybeSingle();
 if(err||!data||data.role!=='founder'){await sb.auth.signOut();shell.hidden=true;gate.hidden=false;error.textContent='Esta cuenta no tiene permiso de fundador.';return}
 gate.hidden=true;shell.hidden=false;
 document.querySelector('.side-bottom strong').textContent=session.user.email||'Fundador';
 document.querySelector('.side-bottom small').textContent='Fundador verificado';
 document.querySelector('.status').innerHTML='<i></i> Conectado a Supabase';
 document.querySelector('.notice').innerHTML='<b>Acceso verificado</b><span>Sesión autenticada y rol de fundador confirmado por la base de datos.</span>';
 document.querySelector('footer span').textContent='Sesión segura · Datos administrativos en Supabase';
 window.dispatchEvent(new Event('pegados:authorized'));
}
document.getElementById('logout').onclick=async()=>{await sb.auth.signOut();location.reload()};
document.getElementById('google-login').onclick=async()=>{
 error.textContent='';
 if(!window.PegadosAdmin){error.textContent='El puente seguro de Android no está disponible. Reinicia PEGADOS CONTROL.';return}
 const {data,error:e}=await sb.auth.signInWithOAuth({provider:'google',options:{redirectTo:'pegadosadmin://auth-callback',skipBrowserRedirect:true}});
 if(e){error.textContent=e.message;return}
 if(!data||!data.url){error.textContent='No se pudo crear la autorización de Google.';return}
 window.PegadosAdmin.startOAuth(data.url);
};
document.getElementById('login-form').onsubmit=async e=>{
 e.preventDefault();error.textContent='';
 const {data,error:err}=await sb.auth.signInWithPassword({email:document.getElementById('login-email').value,password:document.getElementById('login-password').value});
 if(err){error.textContent=err.message;return}await check(data.session);
};
sb.auth.onAuthStateChange((_event,session)=>{setTimeout(()=>check(session),0)});
sb.auth.getSession().then(({data})=>check(data.session));
})();