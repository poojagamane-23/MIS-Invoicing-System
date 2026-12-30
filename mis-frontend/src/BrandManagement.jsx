import React,{useEffect,useState} from 'react';
import {api} from './api';
import './group-management.css';
import './brand-management.css';

export default function BrandManagement({isAdmin,onChanged}){
  const [brands,setBrands]=useState([]);
  const [chains,setChains]=useState([]);
  const [groups,setGroups]=useState([]);
  const [loading,setLoading]=useState(true);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [message,setMessage]=useState('');
  const [search,setSearch]=useState('');
  const [company,setCompany]=useState('all');
  const [group,setGroup]=useState('all');
  const [status,setStatus]=useState('all');
  const [editor,setEditor]=useState(null);
  const [form,setForm]=useState({brandName:'',chainId:''});
  const [confirm,setConfirm]=useState(null);

  async function load(){
    setLoading(true);
    try{
      const [b,c,g]=await Promise.all([api('/brands'),api('/chains'),api('/groups')]);
      setBrands(b);setChains(c);setGroups(g);
    }catch(e){setError(e.message);}
    finally{setLoading(false);}
  }
  useEffect(()=>{load();},[]);
  const companyLabel=c=>c.companyName||c.name;
  const available=chains.filter(c=>c.isActive&&!c.needsSetup)
    .sort((a,b)=>companyLabel(a).localeCompare(companyLabel(b)));
  const active=brands.filter(b=>b.isActive).length;
  const rows=brands.filter(b=>
    (company==='all'||(company==='unassigned'?!b.chainId:b.chainId===company)) &&
    (group==='all'||(group==='unassigned'?!b.groupId:b.groupId===group)) &&
    (status==='all'||(status==='active'?b.isActive:!b.isActive)) &&
    [b.brandId,b.id,b.brandName,b.name,b.companyName,b.groupName,b.chainNumber].join(' ').toLowerCase().includes(search.trim().toLowerCase())
  ).sort((a,b)=>(a.brandName||a.name).localeCompare(b.brandName||b.name));

  function openEditor(b){
    setEditor(b||{});
    setForm({brandName:b?.brandName||b?.name||'',chainId:available.some(c=>c.id===b?.chainId)?b.chainId:''});
    setError('');setMessage('');setConfirm(null);
  }
  function resetFilters(){setSearch('');setCompany('all');setGroup('all');setStatus('all');}
  async function save(e){
    e.preventDefault();setError('');setMessage('');
    const brandName=form.brandName.trim();
    if(!brandName||brandName.length>50){setError('Brand name must contain 1 to 50 characters.');return;}
    if(!available.some(c=>c.id===form.chainId)){setError('Select an active company.');return;}
    setBusy(true);
    try{
      await api('/brands'+(editor.id?'/'+encodeURIComponent(editor.id):''),editor.id?'PUT':'POST',
        {brandName,chainId:form.chainId});
      setMessage(editor.id?'Brand updated successfully.':'Brand added successfully.');
      setEditor(null);resetFilters();await load();onChanged?.();
    }catch(e){setError(e.message);}
    finally{setBusy(false);}
  }
  async function changeStatus(){
    setBusy(true);setError('');setMessage('');
    try{
      const path='/brands/'+encodeURIComponent(confirm.id);
      if(confirm.isActive) await api(path,'DELETE');
      else await api(path+'/active','PATCH',{active:true});
      setMessage(confirm.isActive?'Brand deactivated successfully.':'Brand reactivated successfully.');
      setConfirm(null);resetFilters();await load();onChanged?.();
    }catch(e){setConfirm(null);setError(e.message);}
    finally{setBusy(false);}
  }
  const selected=available.find(c=>c.id===form.chainId);
  return <section className="group-module brand-module">
    {message&&<p className="auth-success group-notice" role="status">{message}</p>}
    {editor!==null?<article className="panel group-form">
      <div className="panel-head"><div><h2>{editor.id?'Update Brand':'Add Brand'}</h2><p>Link the brand to its owning company.</p></div></div>
      <form className="auth-form" onSubmit={save} noValidate>
        {editor.id&&<label>Brand ID<input readOnly value={editor.brandId??editor.id}/></label>}
        <label>Brand name <span className="required">*</span><input autoFocus maxLength={50} aria-required="true" value={form.brandName} onChange={e=>setForm({...form,brandName:e.target.value})} placeholder="Enter brand name"/></label>
        <label>Select company <span className="required">*</span><select value={form.chainId} aria-required="true" onChange={e=>setForm({...form,chainId:e.target.value})}>
          <option value="">Select a company</option>
          {available.map(c=><option value={c.id} key={c.id}>{companyLabel(c)} · {c.chainId}</option>)}
        </select></label>
        {selected&&<div className="brand-company-detail"><span>Group <strong>{selected.groupName||'Unassigned'}</strong></span><span>Chain ID <strong>{selected.chainId}</strong></span><span>GSTN <strong>{selected.gstnNo}</strong></span></div>}
        {!available.length&&<p className="error">Create or complete an active chain before adding a brand.</p>}
        {editor.needsSetup&&<p className="muted">Complete the older brand record with its correct company and name to retain existing links.</p>}
        {error&&<p className="error" role="alert">{error}</p>}
        <div className="group-actions"><button type="button" className="secondary" disabled={busy} onClick={()=>{setEditor(null);setError('');}}>Cancel</button><button className="primary" disabled={busy}>{busy?'Saving…':editor.id?'Update Brand':'Add Brand'}</button></div>
      </form>
    </article>:<>
      <div className="group-stats brand-stats">{[['Total groups',groups.length],['Total chains',chains.length],['Total brands',brands.length],['Active brands',active],['Inactive brands',brands.length-active]].map(([label,value])=><article className="stat" key={label}><span>{label}</span><strong>{loading?'—':value}</strong></article>)}</div>
      <article className="panel records">
        <div className="panel-head records-head"><div><h2>Brands</h2><p>Manage brand records by group and company.</p></div>{isAdmin&&<button className="primary" disabled={busy||loading} onClick={()=>openEditor(null)}>+ Add Brand</button>}</div>
        {error&&<p className="error" role="alert">{error}</p>}
        {confirm&&<div className="group-confirm" role="group" aria-label="Confirm brand status change"><strong>{confirm.isActive?'Deactivate':'Reactivate'} {confirm.brandName||confirm.name}?</strong><p>{confirm.isActive?'The record will be retained. Brands linked to zones or clients cannot be deactivated.':'The brand can be restored if its company is active and its setup is complete.'}</p><div className="group-actions"><button className="secondary" disabled={busy} onClick={()=>setConfirm(null)}>Cancel</button><button className={confirm.isActive?'danger':'primary'} disabled={busy} onClick={changeStatus}>{busy?'Saving…':confirm.isActive?'Deactivate':'Reactivate'}</button></div></div>}
        <div className="table-tools brand-tools">
          <input className="search" value={search} onChange={e=>setSearch(e.target.value)} aria-label="Search brands" placeholder="Search brand, company or ID…"/>
          <label className="group-filter">Company<select value={company} onChange={e=>setCompany(e.target.value)}><option value="all">All companies</option>{chains.map(c=><option value={c.id} key={c.id}>{companyLabel(c)}{c.chainId?' · '+c.chainId:''}</option>)}<option value="unassigned">Unassigned</option></select></label>
          <label className="group-filter">Group<select value={group} onChange={e=>setGroup(e.target.value)}><option value="all">All groups</option>{groups.map(g=><option value={g.id} key={g.id}>{g.name}</option>)}<option value="unassigned">Unassigned</option></select></label>
          <label className="group-filter">Status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="all">All statuses</option><option value="active">Active</option><option value="inactive">Inactive</option></select></label>
          <small>{rows.length} of {brands.length} brands</small>
        </div>
        <div className="table-scroll"><table><thead><tr><th>Brand ID</th><th>Group</th><th>Company</th><th>Brand</th><th>Status</th>{isAdmin&&<th>Actions</th>}</tr></thead><tbody>{rows.map(b=><tr key={b.id}>
          <td className="group-id">{b.brandId??b.id}</td><td>{b.groupName||'Unassigned'}</td>
          <td>{b.companyName||'Unassigned'}{b.chainNumber&&<small className="brand-detail">Chain ID: {b.chainNumber}</small>}</td>
          <td><strong>{b.brandName||b.name}</strong>{b.needsSetup&&<small className="brand-detail">Needs setup</small>}</td>
          <td><span className={'badge '+(b.isActive?'green':'red')}>{b.isActive?'Active':'Inactive'}</span></td>
          {isAdmin&&<td><div className="row-actions"><button className="text-btn" disabled={busy} onClick={()=>openEditor(b)}>Edit</button><button className={b.isActive?'danger-text':'text-btn'} disabled={busy} onClick={()=>{setConfirm(b);setError('');setMessage('');}}>{b.isActive?'Delete':'Reactivate'}</button></div></td>}
        </tr>)}</tbody></table>{!rows.length&&<div className="empty">{loading?'Loading brands…':'No brands found.'}</div>}</div>
        <button className="text-btn group-refresh" disabled={loading||busy} onClick={()=>{setError('');load();}}>Refresh list</button>
      </article>
    </>}
  </section>;
}
