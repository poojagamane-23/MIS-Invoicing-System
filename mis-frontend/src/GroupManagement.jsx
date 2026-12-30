import React, {useEffect, useState} from 'react';
import {api} from './api';
import './group-management.css';

export default function GroupManagement({isAdmin,onChanged}) {
  const [groups,setGroups]=useState([]);
  const [chains,setChains]=useState([]);
  const [loading,setLoading]=useState(true);
  const [error,setError]=useState('');
  const [message,setMessage]=useState('');
  const [search,setSearch]=useState('');
  const [filter,setFilter]=useState('all');
  const [editor,setEditor]=useState(null);
  const [name,setName]=useState('');
  const [confirm,setConfirm]=useState(null);
  const [busy,setBusy]=useState(false);

  async function load(){
    setLoading(true);
    try { const [g,c]=await Promise.all([api('/groups'),api('/chains')]);setGroups(g);setChains(c); }
    catch(e){setError(e.message);}
    finally {setLoading(false);}
  }
  useEffect(()=>{load();},[]);

  function openEditor(group){
    setEditor(group ? {id:group.id} : {});
    setName(group?.name || '');
    setError('');setMessage('');
  }
  async function save(e){
    e.preventDefault();
    setError('');setMessage('');
    const clean=name.trim();
    if(!clean){setError('Group name is required.');return;}
    if(groups.some(g=>g.id!==editor.id && g.name.trim().toLowerCase()===clean.toLowerCase())){
      setError('Group name already exists. Enter a unique group name.');return;
    }
    setBusy(true);
    try{
      await api('/groups'+(editor.id?'/'+encodeURIComponent(editor.id):''),editor.id?'PUT':'POST',{name:clean});
      setMessage(editor.id?'Group updated successfully.':'Group added successfully.');
      setEditor(null);setSearch('');setFilter('all');
      await load();onChanged?.();
    }catch(e){setError(e.message);}
    finally{setBusy(false);}
  }
  async function changeStatus(){
    const group=confirm;
    setBusy(true);setError('');setMessage('');
    try{
      const url='/groups/'+encodeURIComponent(group.id);
      if(group.isActive)await api(url,'DELETE');
      else await api(url+'/active','PATCH',{active:true});
      setMessage(group.isActive?'Group deactivated successfully.':'Group reactivated successfully.');
      setConfirm(null);setSearch('');setFilter('all');
      await load();onChanged?.();
    }catch(e){setConfirm(null);setError(e.message);}
    finally{setBusy(false);}
  }
  const active=groups.filter(g=>g.isActive).length;
  const rows=groups.filter(g=>
    (filter==='all'||(filter==='active' ? g.isActive : !g.isActive)) &&
    (g.id+' '+g.name).toLowerCase().includes(search.trim().toLowerCase())
  ).sort((a,b)=>a.name.localeCompare(b.name));

  return <section className="group-module">
    {message&&<p className="auth-success group-notice" role="status">{message}</p>}
    {editor!==null ? <article className="panel group-form">
      <div className="panel-head">
        <div><h2>{editor.id?'Update Group Name':'Add Group'}</h2><p>Each customer group must have a unique name.</p></div>
      </div>
      <form className="auth-form" onSubmit={save} noValidate>
        {editor.id&&<label>Group ID<input value={editor.id} readOnly/></label>}
        <label>Group name <span className="required">*</span>
          <input autoFocus value={name} onChange={e=>setName(e.target.value)} maxLength={150}
            placeholder="Enter group name" aria-required="true"/>
        </label>
        {!editor.id&&<small>A unique ID will be generated automatically.</small>}
        {error&&<p className="error" role="alert">{error}</p>}
        <div className="group-actions">
          <button type="button" className="secondary" disabled={busy} onClick={()=>{setEditor(null);setError('');}}>Cancel</button>
          <button type="submit" className="primary" disabled={busy}>{busy?'Saving…':editor.id?'Update Group':'Add Group'}</button>
        </div>
      </form>
    </article> : <>
      <div className="group-stats">
        {[['Total groups',groups.length],['Active groups',active],['Inactive groups',groups.length-active]].map(([label,value])=>
          <article className="stat" key={label}><span>{label}</span><strong>{loading?'—':value}</strong></article>
        )}
      </div>
      <article className="panel records">
        <div className="panel-head records-head">
          <div><h2>Customer groups</h2><p>View and manage group records.</p></div>
          {isAdmin&&<button className="primary" disabled={busy||loading} onClick={()=>openEditor(null)}>+ Add Group</button>}
        </div>
        {error&&<p className="error" role="alert">{error}</p>}
        {confirm&&<div className="group-confirm" role="group" aria-label="Confirm status change">
          <strong>{confirm.isActive?'Deactivate':'Reactivate'} {confirm.name}?</strong>
          <p>{confirm.isActive?'This will retain the group in the database. Groups linked to a chain or client cannot be deactivated.':'This makes the group available for use again.'}</p>
          <div className="group-actions">
            <button className="secondary" disabled={busy} onClick={()=>setConfirm(null)}>Cancel</button>
            <button className={confirm.isActive?'danger':'primary'} disabled={busy} onClick={changeStatus}>{busy?'Saving…':confirm.isActive?'Deactivate':'Reactivate'}</button>
          </div>
        </div>}
        <div className="table-tools group-tools">
          <input className="search" aria-label="Search groups" placeholder="Search by name or ID…" value={search} onChange={e=>setSearch(e.target.value)}/>
          <label className="group-filter">Status<select value={filter} onChange={e=>setFilter(e.target.value)}>
            <option value="all">All groups</option><option value="active">Active</option><option value="inactive">Inactive</option>
          </select></label>
          <small>{rows.length} of {groups.length} groups</small>
        </div>
        <div className="table-scroll">
          <table><thead><tr><th>Group ID</th><th>Group Name</th><th>Chain IDs</th><th>Status</th>{isAdmin&&<th>Actions</th>}</tr></thead>
            <tbody>{rows.map(group=><tr key={group.id}>
              <td className="group-id">{group.id}</td><td><strong>{group.name}</strong></td><td>{[...new Set([...chains.filter(c=>c.groupId===group.id).map(c=>String(c.chainId??c.id)),...(group.chainId&&!chains.some(c=>c.id===group.chainId&&c.groupId===group.id)?[group.chainId]:[])])].join(', ')||'—'}</td>
              <td><span className={'badge '+(group.isActive?'green':'red')}>{group.isActive?'Active':'Inactive'}</span></td>
              {isAdmin&&<td><div className="row-actions">
                <button className="text-btn" disabled={busy} onClick={()=>openEditor(group)}>Edit</button>
                <button className={group.isActive?'danger-text':'text-btn'} disabled={busy} onClick={()=>{setConfirm(group);setError('');setMessage('');}}>{group.isActive?'Delete':'Reactivate'}</button>
              </div></td>}
            </tr>)}</tbody>
          </table>
          {!rows.length&&<div className="empty">{loading?'Loading groups…':error?'Unable to load matching groups.':'No groups found.'}</div>}
        </div>
        <button className="text-btn group-refresh" disabled={loading||busy} onClick={()=>{setError('');load();}}>Refresh list</button>
      </article>
    </>}
  </section>;
}
