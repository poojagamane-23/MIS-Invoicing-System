import React, {useEffect,useState} from 'react';
import {api} from './api';
import './group-management.css';
import './chain-management.css';

export default function ChainManagement({isAdmin,onChanged}){
  const [chains,setChains]=useState([]);
  const [groups,setGroups]=useState([]);
  const [loading,setLoading]=useState(true);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [message,setMessage]=useState('');
  const [search,setSearch]=useState('');
  const [groupFilter,setGroupFilter]=useState('all');
  const [statusFilter,setStatusFilter]=useState('all');
  const [editor,setEditor]=useState(null);
  const [form,setForm]=useState({companyName:'',gstnNo:'',groupId:''});
  const [confirm,setConfirm]=useState(null);

  async function load(){
    setLoading(true);
    try{
      const [chainRows,groupRows]=await Promise.all([api('/chains'),api('/groups')]);
      setChains(chainRows);setGroups(groupRows);
    }catch(e){setError(e.message);}
    finally{setLoading(false);}
  }
  useEffect(()=>{load();},[]);
  const activeGroups=groups.filter(g=>g.isActive).sort((a,b)=>a.name.localeCompare(b.name));
  const active=chains.filter(c=>c.isActive).length;
  const rows=chains.filter(c=>
    (groupFilter==='all'||(groupFilter==='legacy'?!c.groupId:c.groupId===groupFilter)) &&
    (statusFilter==='all'||(statusFilter==='active'?c.isActive:!c.isActive)) &&
    [c.chainId,c.id,c.companyName,c.name,c.gstnNo,c.groupName].join(' ').toLowerCase().includes(search.trim().toLowerCase())
  ).sort((a,b)=>(a.companyName||a.name).localeCompare(b.companyName||b.name));
  function openEditor(c){
    setEditor(c||{});setForm({companyName:c?.companyName||c?.name||'',gstnNo:c?.gstnNo||'',groupId:activeGroups.some(g=>g.id===c?.groupId)?c.groupId:''});
    setError('');setMessage('');setConfirm(null);
  }
  async function save(e){
    e.preventDefault();setError('');setMessage('');
    const clean={companyName:form.companyName.trim(),gstnNo:form.gstnNo.trim().toUpperCase(),groupId:form.groupId};
    if(!clean.companyName){setError('Company name is required.');return;}
    if(!clean.gstnNo){setError('GSTN number is required.');return;}
    if(!/^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]$/.test(clean.gstnNo)){
      setError('Enter a valid 15-character GSTN format.');return;
    }
    if(!activeGroups.some(g=>g.id===clean.groupId)){setError('Select an active group.');return;}
    if(chains.some(c=>c.id!==editor.id&&c.gstnNo?.toUpperCase()===clean.gstnNo)){setError('GSTN number already exists.');return;}
    setBusy(true);
    try{
      await api('/chains'+(editor.id?'/'+encodeURIComponent(editor.id):''),editor.id?'PUT':'POST',clean);
      setMessage(editor.id?'Chain updated successfully.':'Chain added successfully.');
      setEditor(null);setSearch('');setGroupFilter('all');setStatusFilter('all');
      await load();onChanged?.();
    }catch(e){setError(e.message);}
    finally{setBusy(false);}
  }
  async function changeStatus(){
    setError('');setMessage('');setBusy(true);
    try{
      const url='/chains/'+encodeURIComponent(confirm.id);
      if(confirm.isActive)await api(url,'DELETE');else await api(url+'/active','PATCH',{active:true});
      setMessage(confirm.isActive?'Chain deactivated successfully.':'Chain reactivated successfully.');
      setConfirm(null);setGroupFilter('all');setSearch('');setStatusFilter('all');
      await load();onChanged?.();
    }catch(e){setConfirm(null);setError(e.message);}
    finally{setBusy(false);}
  }
  function change(key,value){setForm(f=>({...f,[key]:value}));}
  return <section className="group-module chain-module">
    {message&&<p className="auth-success group-notice" role="status">{message}</p>}
    {editor!==null?<article className="panel group-form">
      <div className="panel-head"><div><h2>{editor.id?'Update Chain / Company':'Add Chain / Company'}</h2><p>Each company must have a unique GSTN number and an active group.</p></div></div>
      <form className="auth-form" onSubmit={save} noValidate>
        {editor.id&&<label>Chain ID<input readOnly value={editor.chainId??editor.id}/></label>}
        <label>Company name <span className="required">*</span><input value={form.companyName} onChange={e=>change('companyName',e.target.value)} maxLength={255} autoFocus placeholder="Enter company name" aria-required="true"/></label>
        <label>GSTN number <span className="required">*</span><input value={form.gstnNo} onChange={e=>change('gstnNo',e.target.value.toUpperCase())} maxLength={15} placeholder="15-character GSTIN" aria-required="true"/><small>Enter the company GST registration number. Format validation does not verify registration with the tax authority.</small></label>
        <label>Group name <span className="required">*</span><select value={form.groupId} onChange={e=>change('groupId',e.target.value)} aria-required="true"><option value="">Select an active group</option>{activeGroups.map(g=><option value={g.id} key={g.id}>{g.name}</option>)}</select></label>
        {!activeGroups.length&&<p className="error">Create or reactivate a group before adding a chain.</p>}
        {editor.needsSetup&&<p className="muted">This is an older chain. Enter the correct GSTN and group to complete setup; existing customer references are preserved.</p>}
        {error&&<p className="error" role="alert">{error}</p>}
        <div className="group-actions"><button type="button" className="secondary" disabled={busy} onClick={()=>{setEditor(null);setError('');}}>Cancel</button><button className="primary" disabled={busy}>{busy?'Saving…':editor.id?'Update Chain':'Add Chain'}</button></div>
      </form>
    </article>:<>
      <div className="group-stats">{[['Total chains',chains.length],['Active chains',active],['Inactive chains',chains.length-active]].map(([label,value])=><article className="stat" key={label}><span>{label}</span><strong>{loading?'—':value}</strong></article>)}</div>
      <article className="panel records">
        <div className="panel-head records-head"><div><h2>Chains / Companies</h2><p>Manage company records and group relationships.</p></div>{isAdmin&&<button className="primary" disabled={loading||busy} onClick={()=>openEditor(null)}>+ Add Chain</button>}</div>
        {error&&<p className="error" role="alert">{error}</p>}
        {confirm&&<div className="group-confirm" role="group" aria-label="Confirm status change"><strong>{confirm.isActive?'Deactivate':'Reactivate'} {confirm.companyName||confirm.name}?</strong><p>{confirm.isActive?'The record is retained. Chains linked to a brand or existing customer/billing records cannot be deactivated.':'The chain will be available again if its group is active.'}</p><div className="group-actions"><button className="secondary" disabled={busy} onClick={()=>setConfirm(null)}>Cancel</button><button className={confirm.isActive?'danger':'primary'} disabled={busy} onClick={changeStatus}>{busy?'Saving…':confirm.isActive?'Deactivate':'Reactivate'}</button></div></div>}
        <div className="table-tools chain-tools">
          <input className="search" placeholder="Search company, ID or GSTN…" aria-label="Search chains" value={search} onChange={e=>setSearch(e.target.value)}/>
          <label className="group-filter">Group<select value={groupFilter} onChange={e=>setGroupFilter(e.target.value)}><option value="all">All groups</option>{groups.map(g=><option value={g.id} key={g.id}>{g.name}</option>)}<option value="legacy">Unassigned</option></select></label>
          <label className="group-filter">Status<select value={statusFilter} onChange={e=>setStatusFilter(e.target.value)}><option value="all">All statuses</option><option value="active">Active</option><option value="inactive">Inactive</option></select></label>
          <small>{rows.length} of {chains.length} chains</small>
        </div>
        <div className="table-scroll"><table><thead><tr><th>Chain ID</th><th>Company Name</th><th>GSTN Number</th><th>Group Name</th><th>Status</th>{isAdmin&&<th>Actions</th>}</tr></thead><tbody>{rows.map(c=><tr key={c.id}><td className="group-id">{c.chainId??c.id}</td><td><strong>{c.companyName||c.name}</strong>{c.needsSetup&&<small className="chain-legacy">Needs setup</small>}</td><td>{c.gstnNo||'—'}</td><td>{c.groupName||'Unassigned'}</td><td><span className={'badge '+(c.isActive?'green':'red')}>{c.isActive?'Active':'Inactive'}</span></td>{isAdmin&&<td><div className="row-actions"><button className="text-btn" disabled={busy} onClick={()=>openEditor(c)}>Edit</button><button className={c.isActive?'danger-text':'text-btn'} disabled={busy} onClick={()=>{setConfirm(c);setError('');setMessage('');}}>{c.isActive?'Delete':'Reactivate'}</button></div></td>}</tr>)}</tbody></table>{!rows.length&&<div className="empty">{loading?'Loading chains…':'No chains found.'}</div>}</div>
        <button className="text-btn group-refresh" disabled={loading||busy} onClick={()=>{setError('');load();}}>Refresh list</button>
      </article>
    </>}
  </section>;
}
