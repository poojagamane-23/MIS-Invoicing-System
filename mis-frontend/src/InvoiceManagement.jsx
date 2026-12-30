import React,{useEffect,useRef,useState} from 'react';
import {api,invoicePdf} from './api';
import {money,paid,balance} from './data';
import './invoice-management.css';

const val=x=>x??'—';
const number=i=>i?.invoiceNo??i?.id??'Assigned by system';
const displayDate=x=>x?String(x).replace('T',' '):'Not recorded';

function PdfViewer({invoice,onClose,notice}){
 const [url,setUrl]=useState(''),[error,setError]=useState('');
 useEffect(()=>{let active=true,objectUrl;invoicePdf(invoice.id).then(blob=>{if(active){objectUrl=URL.createObjectURL(blob);setUrl(objectUrl)}}).catch(e=>{if(active)setError(e.message)});return()=>{active=false;if(objectUrl)URL.revokeObjectURL(objectUrl)}},[invoice.id]);
 return <article className="panel im-pdf"><div className="panel-head"><div><h2>Invoice {number(invoice)}</h2><p>PDF preview and download</p></div><button className="secondary" onClick={onClose}>Back to invoices</button></div>
 {notice&&<p className={notice.status==='FAILED'?'error':'im-notice'} role="status">{notice.message}</p>}
 {error?<p className="error" role="alert">{error}</p>:url?<><iframe title={'Invoice '+number(invoice)+' PDF'} src={url}/><div className="modal-actions"><a className="primary im-download" href={url} download={'invoice-'+number(invoice)+'.pdf'}>Download PDF</a></div></>:<p>Loading PDF…</p>}</article>;
}

function InvoiceEditor({estimate,invoice,data,onCancel,onSaved,onPayments,mode}){
 const client=data.clients.find(x=>x.id===(estimate?.clientId||invoice?.clientId));
 const chain=data.chains.find(x=>x.id===(estimate?.chainId||invoice?.chainId));
 const [email,setEmail]=useState(()=>invoice?.emailId||((client?.email||invoice?.clientEmail||'').length<=50?client?.email||invoice?.clientEmail||'':''));
 const [busy,setBusy]=useState(false),[error,setError]=useState('');
 const received=mode==='edit'?(invoice.amountPaid??(invoice.status==='Paid'?invoice.amount:0)):paid(estimate,data.payments);
 const record=mode==='edit'?invoice:estimate;
 const items=[
 ['Invoice number',number(invoice)],['Estimate ID',invoice?.estimatedId??estimate?.estimatedId??invoice?.estimateId??estimate?.id],
 ['Chain ID',invoice?.chainNumber??estimate?.chainNumber??chain?.chainId??record?.chainId],['Company',invoice?.companyName??estimate?.companyName??chain?.companyName],
 ['GSTIN (from chain)',invoice?.chainGstn??chain?.gstnNo],['Client',invoice?.clientName??estimate?.clientName??client?.name],
 ['Service',mode==='edit'?invoice.description:estimate?.service??estimate?.description],['Quantity',record?.qty??record?.quantity],
 ['Cost per unit',money(record?.costPerQty??record?.rate)],['Amount payable',money(mode==='edit'?invoice.amount:estimate?.total)],
 ['GST',record?.gst+'%'],['Amount paid',money(received)],
 ['Balance',money(mode==='edit'?(invoice.balance??Number(invoice.amount)-Number(received)):balance(estimate,data.payments))],
 ['Payment date/time',displayDate(invoice?.dateOfPayment??invoice?.date??data.payments.filter(p=>p.estimateId===estimate?.id).map(p=>p.paidAt??p.date).sort().at(-1))],
 ['Expected delivery date',mode==='edit'?invoice.dateOfService:estimate?.deliveryDate],['Delivery details',record?.deliveryDetails]
 ];
 async function submit(e){e.preventDefault();setBusy(true);setError('');try{
  if(mode==='edit'){const saved=await api('/invoices/'+encodeURIComponent(invoice.id)+'/email','PATCH',{emailId:email.trim()});await onSaved(saved,null,false)}
  else{const result=await api('/estimates/'+encodeURIComponent(estimate.id)+'/invoice','POST',{emailId:email.trim()});await onSaved(result.invoice,result.email,true)}
 }catch(err){setError(err.message)}finally{setBusy(false)}}
 return <article className="panel im-editor"><div className="panel-head"><div><h2>{mode==='edit'?'Update invoice email':'Create Invoice'}</h2><p>Invoice details are read-only. Only the recipient email can be changed.</p></div></div>
 {mode!=='edit'&&received<=0&&<div className="error">Record a partial or full payment before generating this invoice. <button className="text-btn" onClick={onPayments}>Go to Payments</button></div>}
 <form onSubmit={submit}><div className="im-fields">{items.map(([label,value])=><div key={label} className="im-read"><span>{label}</span><strong>{val(value)}</strong></div>)}
 <label><span>Recipient email <b className="required">*</b></span><input type="email" required maxLength={50} value={email} onChange={e=>setEmail(e.target.value)} placeholder="customer@example.com"/></label></div>
 {error&&<p className="error" role="alert">{error}</p>}<div className="modal-actions"><button type="button" className="secondary" disabled={busy} onClick={onCancel}>Cancel</button><button type="submit" className="primary" disabled={busy||(mode!=='edit'&&received<=0)}>{busy?'Processing…':mode==='edit'?'Update Invoice':'Generate Invoice & Send Email'}</button></div></form></article>;
}

function DeleteDialog({invoice,onCancel,onDelete}){
 const ref=useRef(null),[busy,setBusy]=useState(false),[error,setError]=useState('');
 useEffect(()=>{const d=ref.current;d.showModal();return()=>{if(d.open)d.close()}},[]);
 async function remove(){setBusy(true);try{await onDelete(invoice)}catch(e){setError(e.message);setBusy(false)}}
 return <dialog className="modal" ref={ref} aria-labelledby="im-delete" onCancel={e=>{e.preventDefault();if(!busy)onCancel()}}><div className="modal-head"><h2 id="im-delete">Delete invoice?</h2></div><p className="confirm-copy">Delete invoice {number(invoice)}? Payment records are retained. You can regenerate an invoice from Estimate Management.</p>{error&&<p className="error" role="alert">{error}</p>}<div className="modal-actions"><button disabled={busy} className="secondary" onClick={onCancel}>Cancel</button><button disabled={busy} className="danger" onClick={remove}>{busy?'Deleting…':'Delete Invoice'}</button></div></dialog>;
}

export default function InvoiceManagement({data,requestedEstimate,clearRequested,onChanged,onPayments,onEstimates}){
 const [edit,setEdit]=useState(null),[preview,setPreview]=useState(null),[notice,setNotice]=useState(null),[query,setQuery]=useState(''),[status,setStatus]=useState(''),[confirm,setConfirm]=useState(null),[sending,setSending]=useState('');
 const selected=data.estimates.find(e=>e.id===requestedEstimate);
 const existing=data.invoices.find(i=>i.estimateId===requestedEstimate);
 const close=()=>{clearRequested();setEdit(null);setPreview(null)};
 async function saved(invoice,email,showPdf){
  clearRequested();setEdit(null);setNotice(email??{status:'SAVED',message:'Invoice email updated.'});
  if(showPdf)setPreview(invoice);await onChanged();
 }
 async function remove(invoice){await api('/invoices/'+encodeURIComponent(invoice.id),'DELETE');setConfirm(null);setNotice({status:'SAVED',message:'Invoice deleted. Payment records retained.'});await onChanged()}
 async function resend(invoice){setSending(invoice.id);try{setNotice(await api('/invoices/'+encodeURIComponent(invoice.id)+'/send','POST'))}catch(e){setNotice({status:'FAILED',message:e.message})}finally{setSending('')}}
 if(preview)return <PdfViewer invoice={preview} notice={notice} onClose={close}/>;
 if(requestedEstimate&&!selected)return <article className="panel"><p>Estimate unavailable. Refresh the list and try again.</p><button className="secondary" onClick={close}>Back to invoices</button></article>;
 if(selected||edit)return <InvoiceEditor key={selected?.id||edit?.id} estimate={selected||data.estimates.find(e=>e.id===edit?.estimateId)} invoice={edit||existing} data={data} mode={selected?'create':'edit'} onCancel={close} onSaved={saved} onPayments={()=>{close();onPayments()}}/>;
 const rows=data.invoices.filter(i=>(!status||status===i.status)&&[i.invoiceNo,i.id,i.estimatedId,i.estimateId,i.chainId,i.chainNumber,i.companyName,i.clientName].join(' ').toLowerCase().includes(query.trim().toLowerCase())).sort((a,b)=>(b.invoiceNo||0)-(a.invoiceNo||0));
 return <div className="im-page"><div className="stats"><article className="panel im-stat"><small>Total invoices</small><strong>{data.invoices.length}</strong></article><article className="panel im-stat"><small>Partial payment</small><strong>{data.invoices.filter(i=>i.status==='Partial').length}</strong></article><article className="panel im-stat"><small>Fully paid</small><strong>{data.invoices.filter(i=>i.status==='Paid').length}</strong></article><article className="panel im-stat"><small>Outstanding balance</small><strong>{money(data.invoices.reduce((a,i)=>a+Number(i.balance??0),0))}</strong></article></div>
 <article className="panel records"><div className="panel-head records-head"><div><h2>Manage Invoices</h2><p>Search, view, email, edit recipient or delete generated invoices.</p></div><button className="primary" onClick={onEstimates}>Go to estimates</button></div>
 {notice&&<p role="status" className={notice.status==='FAILED'?'error':'im-notice'}>{notice.message}</p>}
 <div className="im-filters"><input className="search" aria-label="Search invoice" placeholder="Invoice no, estimate ID, chain ID, company…" value={query} onChange={e=>setQuery(e.target.value)}/><select aria-label="Payment status" value={status} onChange={e=>setStatus(e.target.value)}><option value="">All statuses</option><option>Partial</option><option>Paid</option></select><button className="secondary" onClick={()=>{setQuery('');setStatus('')}}>Clear</button></div>
 <p className="muted">{rows.length} of {data.invoices.length} invoices</p>
 <div className="table-scroll"><table className="im-table"><thead><tr>{['Invoice no','Estimate ID','Chain ID','Company / Client','Service','Qty','Cost per unit','Payable','Paid','Balance','Status','Actions'].map(x=><th key={x}>{x}</th>)}</tr></thead><tbody>{rows.map(i=><tr key={i.id}><td>{number(i)}{!i.invoiceNo&&<small>Legacy - regenerate</small>}</td><td>{i.estimatedId??i.estimateId}</td><td>{i.chainNumber??i.chainId}</td><td>{i.companyName??'—'}<small>{i.clientName}</small></td><td>{i.description}</td><td>{i.qty??i.quantity}</td><td>{money(i.costPerQty??i.rate)}</td><td>{money(i.amount)}</td><td>{money(i.amountPaid??(i.status==='Paid'?i.amount:0))}</td><td>{money(i.balance??0)}</td><td><span className={'badge '+(i.status==='Paid'?'green':'amber')}>{i.status}</span></td><td><div className="im-actions"><button className="text-btn" onClick={()=>{setNotice(null);setPreview(i)}}>PDF</button><button className="text-btn" onClick={()=>setEdit(i)}>Edit email</button><button className="text-btn" disabled={sending!==''||!i.emailId||!i.invoiceNo} onClick={()=>resend(i)}>{sending===i.id?'Sending…':'Send email'}</button><button className="danger-text" onClick={()=>setConfirm(i)}>Delete</button></div></td></tr>)}</tbody></table>{!rows.length&&<div className="empty"><strong>No invoices found</strong><p>Record a payment or generate an invoice from Estimate Management.</p></div>}</div></article>
 {confirm&&<DeleteDialog invoice={confirm} onCancel={()=>setConfirm(null)} onDelete={remove}/>}</div>;
}
