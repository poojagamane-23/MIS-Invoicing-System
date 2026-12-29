import React,{useState,useEffect,useRef} from 'react';
import {api,clearCsrf} from './api';
const authPages=['login','register','forgot','reset','verify','resend'];
function current(){const hash=location.hash.slice(1);const [page,query]=hash.split('?');return {page:authPages.includes(page)?page:'login',token:new URLSearchParams(query||'').get('token')||''}}
export function AuthScreen({onLogin,notice=''}){
 const [route,setRoute]=useState(current);const [form,setForm]=useState({name:'',email:'',password:'',confirm:'',role:'SALES'});
 const [error,setError]=useState('');const [status,setStatus]=useState(notice);const [busy,setBusy]=useState(false);
 useEffect(()=>{const handler=()=>{setRoute(current());setError('');setStatus('');setForm(f=>({...f,password:'',confirm:''}))};window.addEventListener('hashchange',handler);return()=>window.removeEventListener('hashchange',handler)},[]);
 const page=route.page;
 const titles={login:'Welcome back',register:'Create your account',forgot:'Forgot password?',reset:'Set a new password',verify:'Verify your email',resend:'Resend verification'};
 const details={login:'Sign in to your LedgerDesk workspace.',register:'Register a sales account and verify your email.',forgot:'Enter your email address to request a reset link.',reset:'Choose a new password to regain access.',verify:'Confirm the email address associated with your account.',resend:'Request another verification link.'};
 const change=(k,v)=>setForm(f=>({...f,[k]:v}));
 async function submit(e){e.preventDefault();setBusy(true);setError('');setStatus('');
  try{
    if(['register','reset'].includes(page)&&form.password!==form.confirm)throw Error('Passwords do not match.');
    let payload;
    if(page==='login')payload={email:form.email,password:form.password};
    else if(page==='register')payload={name:form.name,email:form.email,password:form.password,role:'SALES'};
    else if(page==='reset')payload={token:route.token,password:form.password};
    else if(page==='verify')payload={token:route.token};
    else payload={email:form.email};
    const result=await api('/auth/'+page,'POST',payload);
    if(page==='login'){clearCsrf();onLogin(result);return}
    setStatus(result.message);setForm(f=>({...f,password:'',confirm:''}));
  }catch(err){setError(err.message)}finally{setBusy(false)}
 }
 return <div className="auth-layout"><aside className="auth-brand"><div className="brand"><div className="logo">L<span>·</span></div><div><strong>LedgerDesk</strong><small>MIS & invoicing</small></div></div><div className="auth-intro"><span>INTERNAL MANAGEMENT SYSTEM</span><h1>Manage business operations with confidence.</h1><p>One secure workspace for customer management, estimates, invoices, payments and your team.</p><div className="auth-feature">✓ Role-based access<br/>✓ Secure account verification<br/>✓ Centralized business records</div></div><p className="auth-footer">Code-B IMS · LedgerDesk</p></aside>
 <main className="auth-main"><section className="auth-card"><div className="auth-mobile-brand">LedgerDesk</div><h1>{titles[page]}</h1><p className="muted">{details[page]}</p>
 <form className="auth-form" onSubmit={submit}>
 {page==='register'&&<label>Full name<input required maxLength={150} autoComplete="name" value={form.name} onChange={e=>change('name',e.target.value)}/></label>}
 {!['verify','reset'].includes(page)&&<label>Email address<input required type="email" autoComplete="email" value={form.email} onChange={e=>change('email',e.target.value)}/></label>}
 {['login','register','reset'].includes(page)&&<label>Password<input required type="password" autoComplete={page==='login'?'current-password':'new-password'} minLength={page==='login'?1:8} maxLength={72} value={form.password} onChange={e=>change('password',e.target.value)}/></label>}
 {['register','reset'].includes(page)&&<label>Confirm password<input required type="password" minLength={8} maxLength={72} autoComplete="new-password" value={form.confirm} onChange={e=>change('confirm',e.target.value)}/></label>}
 {page==='register'&&<label>Role<select value="SALES" onChange={()=>{}}><option value="SALES">Sales person (non-admin)</option></select><small>Administrator accounts are created by an existing administrator.</small></label>}
 {['reset','verify'].includes(page)&&!route.token&&<p className="error">Open the link from your email first.</p>}
 {error&&<p role="alert" className="error">{error}</p>}{status&&<p role="status" className="auth-success">{status}</p>}
 {page==='login'&&<a href="#forgot" className="auth-link">Forgot password?</a>}
 <button className="primary auth-submit" disabled={busy||(['reset','verify'].includes(page)&&!route.token)}>{busy?'Please wait…':({login:'Sign in',register:'Register',forgot:'Send reset link',reset:'Reset password',verify:'Verify email',resend:'Send verification link'})[page]}</button>
 </form><div className="auth-links">{page==='login'?<>New user? <a href="#register">Create account</a><a href="#resend">Resend verification email</a></>:<a href="#login">Back to sign in</a>}</div></section></main></div>
}
export function UserManagement({currentUser}){
 const [users,setUsers]=useState([]);const [error,setError]=useState('');const [status,setStatus]=useState('');const [busy,setBusy]=useState(false);const [form,setForm]=useState({name:'',email:'',password:'',role:'SALES'});
 async function load(){try{setUsers(await api('/admin/users'))}catch(e){setError(e.message)}}
 useEffect(()=>{load()},[]);
 async function create(e){e.preventDefault();setBusy(true);setError('');setStatus('');try{await api('/admin/users','POST',form);setForm({name:'',email:'',password:'',role:'SALES'});setStatus('Account created. The user must verify their email.');await load()}catch(e){setError(e.message)}finally{setBusy(false)}}
 async function toggle(u){if(!window.confirm((u.active?'Disable ':'Enable ')+u.email+'?'))return;setError('');try{await api('/admin/users/'+u.id+'/active','PATCH',{active:!u.active});await load()}catch(e){setError(e.message)}}
 return <><article className="panel"><div className="panel-head"><div><h2>Add a user</h2><p>Create a sales person or administrator account. A verification link is sent.</p></div></div><form className="auth-form admin-form" onSubmit={create}><div className="form-grid">{[['name','Full name','text'],['email','Email','email'],['password','Initial password','password']].map(([k,l,t])=><label key={k}>{l}<input required type={t} minLength={k==='password'?8:undefined} maxLength={k==='password'?72:150} value={form[k]} onChange={e=>setForm({...form,[k]:e.target.value})}/></label>)}<label>Role<select value={form.role} onChange={e=>setForm({...form,role:e.target.value})}><option value="SALES">Sales person</option><option value="ADMIN">Administrator</option></select></label></div><button className="primary" disabled={busy}>{busy?'Creating…':'Create user'}</button>{error&&<p className="error" role="alert">{error}</p>}{status&&<p className="auth-success" role="status">{status}</p>}</form></article><article className="panel user-table"><div className="panel-head"><h2>Registered users</h2></div><div className="table-scroll"><table><thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Verified</th><th>Status</th><th>Action</th></tr></thead><tbody>{users.map(u=><tr key={u.id}><td>{u.name}</td><td>{u.email}</td><td>{u.role}</td><td>{u.verified?'Yes':'No'}</td><td>{u.active?'Active':'Disabled'}</td><td><button className="secondary" disabled={u.id===currentUser.id} onClick={()=>toggle(u)}>{u.active?'Disable':'Enable'}</button></td></tr>)}</tbody></table></div></article></>
}
