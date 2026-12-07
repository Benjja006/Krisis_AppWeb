import { useEffect, useRef, useState } from 'react';
import { Disc3, Headphones, Library, ListMusic, Music2, Pause, Play, Plus, Search, SkipBack, SkipForward, Trash2, Volume2 } from 'lucide-react';
import { deleteLocalTrack, getLocalTracks, saveLocalTracks } from './services/musicLibrary';

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080';

export default function App() {
  const [tracks, setTracks] = useState([]);
  const [currentId, setCurrentId] = useState(null);
  const [playing, setPlaying] = useState(false);
  const [query, setQuery] = useState('');
  const [apiStatus, setApiStatus] = useState('Comprobando API…');
  const audioRef = useRef(null);
  const inputRef = useRef(null);
  const current = tracks.find(track => track.id === currentId) ?? null;

  useEffect(() => {
    getLocalTracks().then(setTracks).catch(() => setApiStatus('Biblioteca local no disponible en este navegador'));
    fetch(`${API}/api/v1/health`).then(r => r.ok ? r.json() : Promise.reject()).then(() => setApiStatus('API conectada')).catch(() => setApiStatus('API desconectada'));
  }, []);

  useEffect(() => {
    if (!audioRef.current || !current) return;
    const url = URL.createObjectURL(current.blob);
    audioRef.current.src = url;
    if (playing) audioRef.current.play().catch(() => setPlaying(false));
    return () => URL.revokeObjectURL(url);
  }, [currentId]);

  useEffect(() => {
    if (!audioRef.current) return;
    if (playing) audioRef.current.play().catch(() => setPlaying(false));
    else audioRef.current.pause();
  }, [playing]);

  async function addFiles(event) {
    const files = [...(event.target.files || [])];
    await saveLocalTracks(files);
    setTracks(await getLocalTracks());
    event.target.value = '';
  }

  async function removeTrack(id) {
    if (currentId === id) { setPlaying(false); setCurrentId(null); }
    await deleteLocalTrack(id);
    setTracks(await getLocalTracks());
  }

  function selectTrack(track) { setCurrentId(track.id); setPlaying(true); }
  function moveTrack(direction) {
    if (!tracks.length) return;
    const index = tracks.findIndex(track => track.id === currentId);
    const next = (index + direction + tracks.length) % tracks.length;
    setCurrentId(tracks[next].id); setPlaying(true);
  }
  const filtered = tracks.filter(track => track.name.toLowerCase().includes(query.toLowerCase()));

  return <div className="app-shell">
    <aside className="sidebar">
      <div className="brand"><span className="brand-mark"><Disc3 size={22}/></span><span>KRISIS</span></div>
      <div className="nav-label">TU ESPACIO</div>
      <button className="nav-item active"><Headphones size={18}/> Escuchar</button>
      <button className="nav-item"><Library size={18}/> Mi biblioteca</button>
      <button className="nav-item"><ListMusic size={18}/> Playlists</button>
      <div className="sidebar-note"><div className="note-icon"><Music2 size={18}/></div><strong>Tu música, a tu manera.</strong><p>Agrega canciones desde tu dispositivo. Tu biblioteca permanece guardada aquí.</p></div>
      <div className="sidebar-status"><span className={apiStatus === 'API conectada' ? 'status-dot online' : 'status-dot'} />{apiStatus}</div>
    </aside>

    <main className="main-content">
      <header className="topbar"><div><span className="eyebrow">TU UNIVERSO MUSICAL</span><h1>Buenas vibras, siempre.</h1></div><div className="avatar">K</div></header>
      <section className="welcome-card"><div className="welcome-copy"><span className="pill">KRISIS · LOCAL PLAYER</span><h2>La música que<br/>te acompaña.</h2><p>Tu colección personal, disponible incluso sin conexión.</p><button className="primary-button" onClick={() => inputRef.current?.click()}><Plus size={17}/> Agregar canciones</button><input ref={inputRef} type="file" accept="audio/*" multiple hidden onChange={addFiles}/></div><div className="welcome-art"><div className="art-disc"><div className="disc-center"><Music2 size={34}/></div></div><div className="art-orbit orbit-one"/><div className="art-orbit orbit-two"/></div></section>
      <section className="library-section"><div className="section-heading"><div><span className="eyebrow">TU COLECCIÓN</span><h2>Biblioteca local</h2></div><div className="search-box"><Search size={17}/><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Buscar una canción"/></div></div>
        {filtered.length === 0 ? <div className="empty-state"><div className="empty-icon"><Music2 size={26}/></div><h3>{tracks.length ? 'No encontramos esa canción' : 'Tu biblioteca está esperando'}</h3><p>{tracks.length ? 'Prueba con otro nombre.' : 'Selecciona archivos MP3, WAV, FLAC u otros formatos compatibles con tu navegador.'}</p><button className="secondary-button" onClick={() => inputRef.current?.click()}>Seleccionar archivos</button></div> : <div className="track-list">{filtered.map((track, index) => <div className={`track-row ${currentId === track.id ? 'selected' : ''}`} key={track.id}><span className="track-number">{String(index + 1).padStart(2, '0')}</span><button className="track-art" onClick={() => selectTrack(track)}><Music2 size={18}/></button><button className="track-info" onClick={() => selectTrack(track)}><strong>{track.name.replace(/\.[^.]+$/, '')}</strong><span>Archivo local · {(track.size / 1048576).toFixed(1)} MB</span></button><button className="icon-button" aria-label="Eliminar canción" onClick={() => removeTrack(track.id)}><Trash2 size={16}/></button></div>)}</div>}
      </section>
      <div className="privacy-line">Tus archivos de audio permanecen en este navegador. KRISIS no los sube a ningún servidor.</div>
    </main>

    <footer className="player"><div className="now-playing"><div className="mini-cover"><Music2 size={19}/></div><div><strong>{current ? current.name.replace(/\.[^.]+$/, '') : 'Nada reproduciéndose'}</strong><span>{current ? 'Tu biblioteca local' : 'Elige una canción para comenzar'}</span></div></div><div className="player-controls"><div className="control-buttons"><button className="icon-button" onClick={() => moveTrack(-1)} disabled={!tracks.length}><SkipBack size={19}/></button><button className="play-button" onClick={() => current ? setPlaying(!playing) : tracks[0] && selectTrack(tracks[0])}><span>{playing ? <Pause size={18} fill="currentColor"/> : <Play size={18} fill="currentColor"/>}</span></button><button className="icon-button" onClick={() => moveTrack(1)} disabled={!tracks.length}><SkipForward size={19}/></button></div><audio ref={audioRef} onEnded={() => moveTrack(1)} controls={false}/><div className="player-caption">{playing ? 'REPRODUCIENDO' : 'LISTO PARA ESCUCHAR'}</div></div><div className="volume-control"><Volume2 size={18}/><span>LOCAL</span></div></footer>
  </div>;
}
