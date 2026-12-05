import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

function App() {
  const [repoPath, setRepoPath] = useState('');
  const [repoName, setRepoName] = useState('');
  const [chunks, setChunks] = useState(0);
  const [indexStatus, setIndexStatus] = useState('No repository indexed yet.');
  const [indexing, setIndexing] = useState(false);
  const [question, setQuestion] = useState('');
  const [asking, setAsking] = useState(false);
  const [health, setHealth] = useState('Checking backend');
  const [messages, setMessages] = useState([{role:'assistant',text:"Hello! I’m CodeMind AI. Index a repository, then ask me how its code works. I’ll include source files and line ranges used as evidence."}]);

  useEffect(() => {
    fetch('/api/health').then(r=>r.json()).then(d=>setHealth(d.status==='UP'?'Backend connected':'Backend unavailable')).catch(()=>setHealth('Backend unavailable'));
    fetch('/api/projects/current').then(r=>r.json()).then(d=>{
      if(d.indexed){setRepoName(d.repositoryName);setRepoPath(d.repositoryPath||'');setChunks(d.chunks||0);setIndexStatus('Repository index is available in this application session.');}
    }).catch(()=>{});
  }, []);

  async function indexRepository() {
    if(!repoPath.trim()){setIndexStatus('Enter an absolute repository folder path.');return;}
    setIndexing(true);setIndexStatus('Scanning source files and extracting code symbols…');
    try {
      const r=await fetch('/api/projects/index',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({repositoryPath:repoPath.trim()})});
      const d=await r.json();if(!r.ok)throw new Error(d.message||d.detail||d.error||'Indexing failed');
      setRepoName(d.repositoryName||'Repository');setChunks(d.chunksCreated||0);
      setIndexStatus(`Indexed ${d.filesIndexed||0} files and created ${d.chunksCreated||0} searchable chunks.`);
      addMessage('assistant','Repository indexed successfully. Ask me about its architecture, classes, methods or business flows.');
    } catch(e){setIndexStatus(`Error: ${e.message}`);} finally{setIndexing(false);}
  }

  function addMessage(role,text,evidence=[]){setMessages(old=>[...old,{role,text,evidence}]);}
  async function ask(e){
    e?.preventDefault();const q=question.trim();if(!q||asking)return;
    addMessage('user',q);setQuestion('');setAsking(true);
    try{
      const r=await fetch('/api/assistant/chat',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({question:q})});
      const d=await r.json();if(!r.ok)throw new Error(d.message||d.detail||'Request failed');
      addMessage('assistant',`${d.answer||'No answer returned.'}\n\nStatus: ${d.status||'COMPLETED'} · Engine: ${d.engine||'CodeMind AI'}`,d.evidence||[]);
    }catch(err){addMessage('assistant',`I could not complete the request: ${err.message}`);}finally{setAsking(false);}
  }

  return <div className="shell">
    <header className="topbar"><div className="brand"><div className="brand-mark">⌘</div><div><div className="brand-name">CodeMind <span>AI</span></div><div className="tagline">Intelligence for every line of code</div></div></div><div className={`connection ${health==='Backend connected'?'online':''}`}><i/> {health}</div></header>
    <main>
      <section className="hero"><div className="eyebrow">✦ &nbsp; DEVELOPER INTELLIGENCE WORKSPACE</div><h1>Understand your codebase.<br/><span>Build with confidence.</span></h1><p>Connect a local Java repository, index its classes and methods, then ask questions grounded in source code. Your code stays on the machine running this POC.</p></section>
      <section className="workspace">
        <aside className="panel repo-panel"><div className="panel-title"><div className="step">01</div><div><h2>Connect repository</h2><p>Give CodeMind a codebase to understand.</p></div></div>
          <label htmlFor="repo">Repository folder path</label><input id="repo" value={repoPath} onChange={e=>setRepoPath(e.target.value)} placeholder="/Users/you/work/customer-service"/>
          <button className="primary full" onClick={indexRepository} disabled={indexing}>{indexing?'◌  Analyzing repository…':<>Analyze repository <b>→</b></>}</button>
          <div className="status">{indexStatus}</div><div className="metrics"><div><span>Repository</span><strong>{repoName||'—'}</strong></div><div><span>Code chunks</span><strong>{chunks.toLocaleString()}</strong></div></div>
          <div className="note"><b>ⓘ</b><p>Java AST extraction plus text indexing for XML, YAML, properties, Markdown, JSON, SQL, JS and TS files.</p></div>
          <div className="note privacy"><b>◈</b><p>Local-first POC. Do not index secrets, private keys or production credentials.</p></div>
        </aside>
        <section className="panel assistant"><div className="assistant-head"><div className="avatar">✧</div><div className="assistant-name"><h2>Codebase assistant</h2><p>Ask questions. Get answers with source evidence.</p></div><div className="chip"><i/> AI ASSISTANT</div></div>
          <div className="suggestions"><button onClick={()=>setQuestion('Explain the overall application architecture')}>Explain architecture</button><button onClick={()=>setQuestion('Where are the REST controllers defined?')}>Find REST controllers</button><button onClick={()=>setQuestion('Explain the customer onboarding flow')}>Trace onboarding flow</button></div>
          <div className="messages" aria-live="polite">{messages.map((m,i)=><div className={`message ${m.role}`} key={i}>{m.role==='assistant'&&<div className="mini-avatar">✧</div>}<div className="message-main"><div className="message-label">{m.role==='assistant'?'CODEMIND AI':'YOU'}</div><div className="bubble">{m.text}</div>{m.evidence?.length>0&&<div className="evidence"><strong>Source evidence</strong>{m.evidence.map((x,j)=><div className="evidence-line" key={j}><span>⌁ &nbsp;{x.file}</span><small>{x.symbol} · L{x.startLine}–{x.endLine}</small></div>)}</div>}</div></div>)}{asking&&<div className="thinking">◌ &nbsp; Searching indexed code and preparing an answer…</div>}</div>
          <form className="composer" onSubmit={ask}><textarea value={question} onChange={e=>setQuestion(e.target.value)} placeholder="Ask anything about your repository…" rows="1" onKeyDown={e=>{if(e.key==='Enter'&&!e.shiftKey){e.preventDefault();ask();}}}/><button className="send" type="submit" disabled={asking||!question.trim()}>↑</button></form><div className="hint">Enter to send · Shift + Enter for a new line · Answers include source evidence where available</div>
        </section>
      </section>
    </main>
    <footer>CODEMIND AI &nbsp;·&nbsp; POC 1.0 &nbsp;·&nbsp; LOCAL REPOSITORY ANALYSIS</footer>
  </div>;
}
createRoot(document.getElementById('root')).render(<App />);
