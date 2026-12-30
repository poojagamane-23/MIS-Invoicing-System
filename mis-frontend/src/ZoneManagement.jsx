import React,{useEffect,useState} from 'react';
import {api} from './api';
import './group-management.css';
import './zone-management.css';

export default function ZoneManagement({isAdmin,onChanged}){
  const [zones,setZones]=useState([]);
  const [brands,setBrands]=useState([]);
  const [chains,setChains]=useState([]);
  const [groups,setGroups]=useState([]);
  const [loading,setLoading]=useState(true);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [message,setMessage]=useState('');
  const [search,setSearch]=useState('');
  const [brandFilter,setBrandFilter]=useState('all');
  const [company,setCompany]=useState('all');
  const [group,setGroup]=useState('all');
  const [status,setStatus]=useState('all');
  const [editor,setEditor]=useState(null);
  const [form,setForm]=useState({zoneName:'',brandId:''});
  const [confirm,setConfirm]=useState(null);

  async function load(){
    setLoading(true);
    try{
      const [z,b,c,g]=await Promise.all([api('/subzones'),api('/brands'),api('/chains'),api('/groups')]);
      setZones(z);setBrands(b);setChains(c);setGroups(g);
    }catch(e){setError(e.message);}
    finally{setLoading(false);}
  }
  useEffect(()=>{load();},[]);
  const brandLabel=b=>b.brandName||b.name;
  const companyLabel=c=>c.companyName||c.name;
  const selectable=b=>b.isActive&&!b.needsSetup&&chains.some(c=>c.id===b.chainId&&c.isActive);
  const sortedBrands=[...brands].sort((a,b)=>brandLabel(a).localeCompare(brandLabel(b)));
  const active=zones.filter(z=>z.isActive).length;
  const matches=(value,filter)=>filter==='all'||(filter==='unassigned'?!value:value===filter);
  const rows=zones.filter(z=>
    matches(z.brandId,brandFilter)&&matches(z.chainId,company)&&matches(z.groupId,group)&&
    (status==='all'||(status==='active'?z.isActive:!z.isActive))&&
    [z.zoneId,z.id,z.zoneName,z.name,z.brandName,z.companyName,z.groupName].join(' ').toLowerCase().includes(search.trim().toLowerCase())
  ).sort((a,b)=>(a.zoneName||a.name).localeCompare(b.zoneName||b.name));

  function resetFilters(){setSearch('');setBrandFilter('all');setCompany('all');setGroup('all');setStatus('all');}
  function openEditor(z){
    setEditor(z||{});
    setForm({zoneName:z?.zoneName||z?.name||'',brandId:brands.some(b=>b.id===z?.brandId&&selectable(b))?z.brandId:''});
    setError('');setMessage('');setConfirm(null);
  }
  async function save(e){
    e.preventDefault();setError('');setMessage('');
    const zoneName=form.zoneName.trim();
    if(!zoneName||zoneName.length>50){setError('Zone name must contain 1 to 50 characters.');return;}
    if(!brands.some(b=>b.id===form.brandId&&selectable(b))){setError('Select an active brand.');return;}
    setBusy(true);
    try{
      await api('/subzones'+(editor.id?'/'+encodeURIComponent(editor.id):''),editor.id?'PUT':'POST',{zoneName,brandId:form.brandId});
      setMessage(editor.id?'Zone updated successfully.':'Zone added successfully.');
      setEditor(null);resetFilters();await load();onChanged?.();
    }catch(e){setError(e.message);}
    finally{setBusy(false);}
  }
  async function changeStatus(){
    setBusy(true);setError('');setMessage('');
    try{
      const path='/subzones/'+encodeURIComponent(confirm.id);
      if(confirm.isActive)await api(path,'DELETE');
      else await api(path+'/active','PATCH',{active:true});
      setMessage(confirm.isActive?'Zone deactivated successfully.':'Zone reactivated successfully.');
      setConfirm(null);resetFilters();await load();onChanged?.();
    }catch(e){setConfirm(null);setError(e.message);}
    finally{setBusy(false);}
  }
  const selected=brands.find(b=>b.id===form.brandId);
  return <section className="group-module zone-module">
    {message&&<p className="auth-success group-notice" role="status">{message}</p>}
    {editor!==null?<article className="panel group-form">
      <div className="panel-head"><div><h2>{editor.id?'Update Zone':'Add Zone'}</h2><p>Assign the location to its owning brand.</p></div></div>
      <form className="auth-form" onSubmit={save} noValidate>
        {editor.id&&<label>Zone ID<input readOnly value={editor.zoneId??editor.id}/></label>}
        <label>Zone name <span className="required">*</span><input autoFocus maxLength={50} aria-required="true" value={form.zoneName} onChange={e=>setForm({...form,zoneName:e.target.value})} placeholder="Enter zone name"/></label>
        <label>Select brand <span className="required">*</span><select value={form.brandId} aria-required="true" onChange={e=>setForm({...form,brandId:e.target.value})}>
          <option value="">Select a brand</option>
          {sortedBrands.map(b=><option value={b.id} key={b.id} disabled={!selectable(b)}>{brandLabel(b)}{b.companyName?' · '+b.companyName:''}{b.brandId?' · '+b.brandId:''}{!selectable(b)?' (unavailable)':''}</option>)}
        </select></label>
        {selected&&<div className="zone-parent-detail"><span>Brand ID <strong>{selected.brandId??selected.id}</strong></span><span>Company <strong>{selected.companyName||'Unassigned'}</strong></span><span>Group <strong>{selected.groupName||'Unassigned'}</strong></span><span>GSTN <strong>{selected.gstnNo||'—'}</strong></span></div>}
        {!brands.some(selectable)&&<p className="error">Create or complete an active brand before adding a zone.</p>}
        {editor.needsSetup&&<p className="muted">Complete this older zone with its correct brand and name. Existing references will be retained.</p>}
        {error&&<p className="error" role="alert">{error}</p>}
        <div className="group-actions"><button type="button" className="secondary" disabled={busy} onClick={()=>{setEditor(null);setError('');}}>Cancel</button><button className="primary" disabled={busy}>{busy?'Saving…':editor.id?'Update Zone':'Add Zone'}</button></div>
      </form>
    </article>:<>
      <div className="group-stats zone-stats">{[['Total groups',groups.length],['Total chains',chains.length],['Total brands',brands.length],['Total zones',zones.length],['Active zones',active],['Inactive zones',zones.length-active]].map(([label,value])=><article className="stat" key={label}><span>{label}</span><strong>{loading?'—':value}</strong></article>)}</div>
      <article className="panel records">
        <div className="panel-head records-head"><div><h2>Zones / Subzones</h2><p>Manage operational locations by brand, company and group.</p></div>{isAdmin&&<button className="primary" disabled={loading||busy} onClick={()=>openEditor(null)}>+ Add Zone</button>}</div>
        {error&&<p className="error" role="alert">{error}</p>}
        {confirm&&<div className="group-confirm" role="group" aria-label="Confirm zone status change"><strong>{confirm.isActive?'Deactivate':'Reactivate'} {confirm.zoneName||confirm.name}?</strong><p>{confirm.isActive?'The zone will be retained for existing records but cannot be selected for new customer assignments.':'The zone can be restored if its brand and company are active and its setup is complete.'}</p><div className="group-actions"><button className="secondary" disabled={busy} onClick={()=>setConfirm(null)}>Cancel</button><button className={confirm.isActive?'danger':'primary'} disabled={busy} onClick={changeStatus}>{busy?'Saving…':confirm.isActive?'Deactivate':'Reactivate'}</button></div></div>}
        <div className="table-tools zone-tools">
          <input className="search" value={search} onChange={e=>setSearch(e.target.value)} aria-label="Search zones" placeholder="Search zone, brand or ID…"/>
          <label className="group-filter">Brand<select value={brandFilter} onChange={e=>setBrandFilter(e.target.value)}><option value="all">All brands</option>{sortedBrands.map(b=><option value={b.id} key={b.id}>{brandLabel(b)}{b.companyName?' · '+b.companyName:''}</option>)}<option value="unassigned">Unassigned</option></select></label>
          <label className="group-filter">Company<select value={company} onChange={e=>setCompany(e.target.value)}><option value="all">All companies</option>{chains.map(c=><option value={c.id} key={c.id}>{companyLabel(c)}{c.chainId?' · '+c.chainId:''}</option>)}<option value="unassigned">Unassigned</option></select></label>
          <label className="group-filter">Group<select value={group} onChange={e=>setGroup(e.target.value)}><option value="all">All groups</option>{groups.map(g=><option value={g.id} key={g.id}>{g.name}</option>)}<option value="unassigned">Unassigned</option></select></label>
          <label className="group-filter">Status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="all">All statuses</option><option value="active">Active</option><option value="inactive">Inactive</option></select></label>
          <small>{rows.length} of {zones.length} zones</small>
        </div>
        <div className="table-scroll"><table><thead><tr><th>Zone ID</th><th>Zone</th><th>Brand</th><th>Company</th><th>Group</th><th>Status</th>{isAdmin&&<th>Actions</th>}</tr></thead><tbody>{rows.map(z=><tr key={z.id}>
          <td className="group-id">{z.zoneId??z.id}</td>
          <td><strong>{z.zoneName||z.name}</strong>{z.needsSetup&&<small className="zone-detail">Needs setup</small>}</td>
          <td>{z.brandName||'Unassigned'}{z.brandNumber&&<small className="zone-detail">Brand ID: {z.brandNumber}</small>}</td>
          <td>{z.companyName||'Unassigned'}</td><td>{z.groupName||'Unassigned'}</td>
          <td><span className={'badge '+(z.isActive?'green':'red')}>{z.isActive?'Active':'Inactive'}</span></td>
          {isAdmin&&<td><div className="row-actions"><button className="text-btn" disabled={busy} onClick={()=>openEditor(z)}>Edit</button><button className={z.isActive?'danger-text':'text-btn'} disabled={busy} onClick={()=>{setConfirm(z);setError('');setMessage('');}}>{z.isActive?'Delete':'Reactivate'}</button></div></td>}
        </tr>)}</tbody></table>{!rows.length&&<div className="empty">{loading?'Loading zones…':'No zones found.'}</div>}</div>
        <button className="text-btn group-refresh" disabled={loading||busy} onClick={()=>{setError('');load();}}>Refresh list</button>
      </article>
    </>}
  </section>;
}
