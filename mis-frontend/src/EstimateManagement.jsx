import React,{useEffect,useRef,useState} from 'react';
import {api} from './api';
import {today,money,subtotal,tax,total} from './data';
import './estimate-management.css';

const active=x=>x.isActive!==false&&!x.needsSetup;
const label=x=>x?.companyName||x?.brandName||x?.zoneName||x?.name||'—';
const blank=()=>({group:'',chain:'',brand:'',zone:'',clientId:'',description:'',quantity:1,rate:'',date:today(),deliveryDate:'',deliveryDetails:'',gst:0,status:'Draft'});

function EstimateEditor({row,data,onClose,onSave,onClients}){
 const locked=Boolean(row&&data.payments.some(p=>p.estimateId===row.id));
 const c=data.clients.find(x=>x.id===row?.clientId);
 const [form,setForm]=useState(()=>row?{...blank(),...row,group:c?.group||'',chain:c?.chain||'',brand:c?.brand||'',zone:c?.subzone||'',description:row.service||row.description,deliveryDate:row.deliveryDate||'',deliveryDetails:row.deliveryDetails||''}:blank());
 const [busy,setBusy]=useState(false),[error,setError]=useState('');
 const groups=data.groups.filter(active);
 const chains=data.chains.filter(x=>active(x)&&x.groupId===form.group);
 const brands=data.brands.filter(x=>active(x)&&x.chainId===form.chain);
 const zones=data.subzones.filter(x=>active(x)&&x.brandId===form.brand);
 const clients=data.clients.filter(x=>x.group===form.group&&x.chain===form.chain&&x.brand===form.brand&&x.subzone===form.zone);
 const update=(key,value,reset=[])=>setForm(f=>({...f,[key]:value,...Object.fromEntries(reset.map(k=>[k,'']))}));
 const select=(title,key,items,format,reset=[]) => <label><span>{title} <b className="required">*</b></span><select required disabled={locked} value={form[key]} onChange={e=>update(key,e.target.value,reset)}><option value="">Select {title.toLowerCase()}</option>{items.map(x=><option key={x.id} value={x.id}>{format(x)}</option>)}</select></label>;
 async function submit(e){
  e.preventDefault();setBusy(true);setError('');
  try{
   await onSave({clientId:form.clientId,date:form.date,description:form.description.trim(),quantity:Number(form.quantity),rate:Number(form.rate),gst:Number(form.gst),status:form.status,deliveryDate:form.deliveryDate,deliveryDetails:form.deliveryDetails.trim()},row);
  }catch(err){setError(err.message)}finally{setBusy(false)}
 }
 return <article className="panel em-editor"><div className="panel-head"><div><h2>{row?'Update Estimate':'Create Estimate'}</h2><p>Choose the customer hierarchy, service and delivery schedule.</p></div></div>
 <form onSubmit={submit}>{locked&&<p className="em-hint">Payment recorded: client, estimate date, quantity, cost and GST are locked. You can update service and delivery details.</p>}<div className="em-form">
 <section><h3>Client details</h3>
 {select('Group','group',groups,label,['chain','brand','zone','clientId'])}
 {select('Chain ID / Company','chain',chains,x=>label(x)+' · '+x.chainId,['brand','zone','clientId'])}
 {select('Brand','brand',brands,label,['zone','clientId'])}
 {select('Zone','zone',zones,label,['clientId'])}
 {select('Client','clientId',clients,x=>x.name+' · '+x.id)}
 {form.zone&&!clients.length&&<p className="em-hint">No client is registered for this hierarchy. <button type="button" className="text-btn" onClick={onClients}>Go to Clients</button> to add one.</p>}
 <label><span>Service provided <b className="required">*</b></span><input required maxLength={100} value={form.description} onChange={e=>update('description',e.target.value)} placeholder="e.g. Equipment maintenance"/></label>
 <label><span>Estimate date <b className="required">*</b></span><input type="date" required disabled={locked} value={form.date} onChange={e=>update('date',e.target.value)}/></label>
 </section>
 <section><h3>Cost and delivery</h3>
 <div className="em-pair"><label><span>Total quantity (units) <b className="required">*</b></span><input required disabled={locked} type="number" min="1" max="10000" step="1" value={form.quantity} onChange={e=>update('quantity',e.target.value)}/></label>
 <label><span>Cost per unit (₹) <b className="required">*</b></span><input required disabled={locked} type="number" min=".01" max="99999999.99" step=".01" value={form.rate} onChange={e=>update('rate',e.target.value)}/></label></div>
 <div className="em-calculation"><span>Estimated amount (before GST)<strong>{money(subtotal(form))}</strong></span><span>GST amount<strong>{money(tax(form))}</strong></span><span>Total including GST<strong>{money(total(form))}</strong></span></div>
 <div className="em-pair"><label><span>GST (%)</span><select disabled={locked} value={form.gst} onChange={e=>update('gst',e.target.value)}>{[0,5,12,18,28].map(x=><option key={x}>{x}</option>)}</select></label>
 <label><span>Status</span><select value={form.status} onChange={e=>update('status',e.target.value)}>{['Draft','Sent','Accepted'].map(x=><option key={x}>{x}</option>)}</select></label></div>
 <label><span>Expected delivery date <b className="required">*</b></span><input type="date" required min={form.date} value={form.deliveryDate} onChange={e=>update('deliveryDate',e.target.value)}/></label>
 <label><span>Other delivery details</span><textarea rows="3" maxLength={100} value={form.deliveryDetails} onChange={e=>update('deliveryDetails',e.target.value)} placeholder="Delivery address, timeline or milestone"/><small>{form.deliveryDetails.length}/100</small></label>
 </section></div>
 {error&&<p className="error" role="alert">{error}</p>}
 <div className="modal-actions"><button type="button" className="secondary" onClick={onClose} disabled={busy}>Cancel</button><button className="primary" disabled={busy||!clients.some(x=>x.id===form.clientId)}>{busy?'Saving…':row?'Update and Save Estimate':'Create and Save Estimate'}</button></div>
 </form></article>;
}

function ConfirmDelete({row,onClose,onDelete}){
 const ref=useRef(null),[busy,setBusy]=useState(false),[error,setError]=useState('');
 useEffect(()=>{const d=ref.current;d.showModal();return()=>{if(d.open)d.close()}},[]);
 async function confirm(){setBusy(true);try{await onDelete(row)}catch(e){setError(e.message);setBusy(false)}}
 return <dialog className="modal" ref={ref} onCancel={e=>{e.preventDefault();if(!busy)onClose()}} aria-labelledby="em-confirm-title"><div className="modal-head"><h2 id="em-confirm-title">Delete estimate?</h2></div><p className="confirm-copy">Delete estimate {row.estimatedId??row.id} for {row.clientName}? This action cannot be undone.</p>{error&&<p className="error" role="alert">{error}</p>}<div className="modal-actions"><button className="secondary" disabled={busy} onClick={onClose}>Cancel</button><button className="danger" disabled={busy} onClick={confirm}>{busy?'Deleting…':'Delete Estimate'}</button></div></dialog>;
}

export default function EstimateManagement({data,onChanged,onClients,onGenerate}){
 const [editor,setEditor]=useState(null),[confirm,setConfirm]=useState(null),[query,setQuery]=useState(''),[group,setGroup]=useState(''),[brand,setBrand]=useState(''),[status,setStatus]=useState(''),[message,setMessage]=useState('');
 const rows=data.estimates;
 const display=e=>({group:e.groupName||'—',brand:e.brandName||'—',zone:e.zoneName||'—',client:e.clientName||data.clients.find(c=>c.id===e.clientId)?.name||e.clientId,company:e.companyName||label(data.chains.find(c=>c.id===e.chainId))});
 const groups=[...new Set(rows.map(e=>e.groupName).filter(Boolean))].sort(),brands=[...new Set(rows.map(e=>e.brandName).filter(Boolean))].sort();
 const filtered=rows.filter(e=>{const d=display(e);return (!group||group===d.group)&&(!brand||brand===d.brand)&&(!status||status===e.status)&&[e.estimatedId,e.id,e.clientId,e.chainId,e.chainNumber,e.service,e.description,...Object.values(d)].join(' ').toLowerCase().includes(query.trim().toLowerCase())}).sort((a,b)=>(b.estimatedId||0)-(a.estimatedId||0));
 async function save(payload,row){await api('/estimates'+(row?'/'+encodeURIComponent(row.id):''),row?'PUT':'POST',payload);setEditor(null);setMessage(row?'Estimate updated successfully.':'Estimate created successfully.');await onChanged()}
 async function remove(row){await api('/estimates/'+encodeURIComponent(row.id),'DELETE');setConfirm(null);setMessage('Estimate deleted successfully.');await onChanged()}
 if(editor)return <EstimateEditor key={editor.row?.id||'new'} row={editor.row} data={data} onClose={()=>setEditor(null)} onSave={save} onClients={onClients}/>;
 return <div className="em-page">
 <div className="stats em-stats">{[['Total estimates',rows.length],['Estimated amount',money(rows.reduce((s,e)=>s+Number(e.totalCost??e.subtotal),0))],['Total with GST',money(rows.reduce((s,e)=>s+Number(e.total),0))],['Accepted',rows.filter(e=>e.status==='Accepted').length]].map(([name,value])=><article className="panel em-stat" key={name}><small>{name}</small><strong>{value}</strong></article>)}</div>
 <article className="panel records"><div className="panel-head records-head"><div><h2>Manage Estimates</h2><p>View, create, update and delete client estimates.</p></div><button className="primary" onClick={()=>{setMessage('');setEditor({row:null})}}>+ Create Estimate</button></div>
 {message&&<p className="em-success" role="status">{message}</p>}
 <div className="em-filters"><input className="search" aria-label="Search estimates" placeholder="Search client, company, ID or service…" value={query} onChange={e=>setQuery(e.target.value)}/><select aria-label="Filter by group" value={group} onChange={e=>setGroup(e.target.value)}><option value="">All groups</option>{groups.map(x=><option key={x}>{x}</option>)}</select><select aria-label="Filter by brand" value={brand} onChange={e=>setBrand(e.target.value)}><option value="">All brands</option>{brands.map(x=><option key={x}>{x}</option>)}</select><select aria-label="Filter by status" value={status} onChange={e=>setStatus(e.target.value)}><option value="">All statuses</option>{['Draft','Sent','Accepted'].map(x=><option key={x}>{x}</option>)}</select><button className="secondary" onClick={()=>{setQuery('');setGroup('');setBrand('');setStatus('')}}>Clear</button></div>
 <p className="em-count">{filtered.length} of {rows.length} estimates</p>
 <div className="table-scroll"><table className="em-table"><thead><tr>{['Estimate ID','Client / Company','Group','Chain ID','Brand','Zone','Service','Units','Cost per unit','Estimated amount','Delivery','Status','Actions'].map(x=><th key={x}>{x}</th>)}</tr></thead><tbody>{filtered.map(e=>{const d=display(e);const locked=data.payments.some(p=>p.estimateId===e.id);return <tr key={e.id}><td>{e.estimatedId??e.id}{e.needsSetup&&<small className="em-legacy">Needs setup</small>}</td><td><strong>{d.client}</strong><small>{d.company}</small></td><td>{d.group}</td><td>{e.chainNumber??e.chainId}</td><td>{d.brand}</td><td>{d.zone}</td><td>{e.service||e.description}</td><td>{e.qty??e.quantity}</td><td>{money(e.costPerUnit??e.rate)}</td><td>{money(e.totalCost??e.subtotal)}<small>{money(e.total)} with GST</small></td><td>{e.deliveryDate||'—'}<small>{e.deliveryDetails}</small></td><td><span className={'badge '+(e.status==='Accepted'?'green':'amber')}>{e.status}</span></td><td><div className="im-actions"><button className="text-btn" onClick={()=>{setMessage('');setEditor({row:e})}}>Edit</button>{locked?<small>Payment recorded</small>:<button className="danger-text" onClick={()=>setConfirm(e)}>Delete</button>}<button className="primary" onClick={()=>onGenerate(e.id)}>Generate Invoice</button></div></td></tr>})}</tbody></table>{!filtered.length&&<div className="empty"><strong>No estimates found</strong><p>{rows.length?'Try different filters.':'Create an estimate after setting up the customer hierarchy and client.'}</p></div>}</div></article>
 {confirm&&<ConfirmDelete row={confirm} onClose={()=>setConfirm(null)} onDelete={remove}/>}
 </div>;
}
