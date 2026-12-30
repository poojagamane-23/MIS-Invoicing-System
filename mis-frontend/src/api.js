// Same-origin /api via Vite proxy during development. No authentication token in localStorage.
const BASE=(import.meta.env.VITE_API_BASE_URL||'/api').replace(/\/$/,'');
let csrf=null;
export function clearCsrf(){csrf=null;}
async function response(path,options={}){
 const res=await fetch(BASE+path,{credentials:'include',...options});
 if(res.status===204)return null;
 let body;
 try{body=await res.json()}catch{body=null;}
 if(!res.ok){
  const e=new Error(body?.errors?Object.values(body.errors).join('. '):body?.message||'Request failed ('+res.status+')');e.status=res.status;throw e;
 }
 return body;
}
async function getCsrf(){if(!csrf)csrf=await response('/auth/csrf');return csrf;}
export async function api(path,method='GET',body){
 const headers={};
 if(body!==undefined)headers['Content-Type']='application/json';
 if(!['GET','HEAD','OPTIONS'].includes(method)){
  const token=await getCsrf();headers[token.headerName]=token.token;
 }
 try{return await response(path,{method,headers,...(body===undefined?{}:{body:JSON.stringify(body)})})}
 catch(e){if(e.status===401||e.status===403)clearCsrf();
  if(e.status===401&&!path.startsWith('/auth/'))window.dispatchEvent(new Event('ims-session-ended'));
  throw e;
 }
}

export async function invoicePdf(id){
 const res=await fetch(BASE+'/invoices/'+encodeURIComponent(id)+'/pdf',{credentials:'include'});
 if(res.status===401)window.dispatchEvent(new Event('ims-session-ended'));
 if(!res.ok)throw new Error('Unable to load invoice PDF ('+res.status+')');
 if(!(res.headers.get('content-type')||'').includes('application/pdf'))throw new Error('Invalid PDF response');
 return res.blob();
}
