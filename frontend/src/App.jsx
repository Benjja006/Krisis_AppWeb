import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Album, ArrowRight, BadgeCheck, Check, ChevronDown, CircleUserRound, Disc3, Heart, Headphones,
  Library, ListMusic, LogOut, Music2, Plus, Search, ShieldCheck, Sparkles, Trash2, Trophy,
  UserRound, X
} from 'lucide-react';
import MusicPlayer from './components/MusicPlayer';
import { useAudioPlayer } from './hooks/useAudioPlayer';
import { api, clearSession, getCachedUser, getToken, saveSession } from './services/api';
import { addTrackToLocalPlaylist, createLocalPlaylist, deleteLocalPlaylist, deleteLocalTrack, ensureLocalTrackHash, getLocalHistory, getLocalPlaylists, getLocalTracks, recordLocalPlay, removeTrackFromLocalPlaylist, saveLocalTracks } from './services/musicLibrary';

const NAV = [
  { id: 'listen', label: 'Escuchar', icon: Headphones },
  { id: 'library', label: 'Mi biblioteca', icon: Library },
  { id: 'catalog', label: 'Explorar catálogo', icon: Disc3 },
  { id: 'playlists', label: 'Playlists', icon: ListMusic },
  { id: 'account', label: 'Mi cuenta', icon: CircleUserRound },
  { id: 'membership', label: 'Membresía', icon: BadgeCheck },
  { id: 'community', label: 'Comunidad', icon: Trophy },
  { id: 'cosmetics', label: 'Cosméticos', icon: Sparkles },
];

function formatBytes(bytes) {
  if (!bytes) return '0 MB';
  const mb = bytes / 1024 / 1024;
  return `${mb < 10 ? mb.toFixed(1) : mb.toFixed(0)} MB`;
}
function limitUtf8(value, maxBytes) {
  const encoder = new TextEncoder();
  let output = '';
  for (const character of String(value ?? '')) {
    const candidate = output + character;
    if (encoder.encode(candidate).length > maxBytes) break;
    output = candidate;
  }
  return output.trim();
}
function PageHeading({ eyebrow, title, description, action }) {
  return <div className="page-heading"><div><span className="eyebrow">{eyebrow}</span><h1>{title}</h1>{description && <p>{description}</p>}</div>{action}</div>;
}
function EmptyState({ title, text, action }) {
  return <div className="empty-state"><div className="empty-icon"><Music2 size={25}/></div><h3>{title}</h3><p>{text}</p>{action}</div>;
}
function TrackTable({ tracks, currentId, onPlay, onDelete, onFavorite, favorites = [] }) {
  if (!tracks.length) return <EmptyState title="Todavía no hay canciones" text="Agrega archivos de audio desde tu dispositivo para escucharlos sin conexión."/>;
  return <div className="track-table">
    <div className="track-table-head"><span>#</span><span>TÍTULO</span><span>ORIGEN / TAMAÑO</span><span>ACCIONES</span></div>
    {tracks.map((track, index) => <div className={`track-table-row ${currentId === track.id ? 'selected' : ''}`} key={track.id}>
      <span className="track-index">{String(index + 1).padStart(2, '0')}</span>
      <button className="track-title-button" onClick={() => onPlay(track)}><span className="track-art"><Music2 size={17}/></span><span><strong>{track.name.replace(/\.[^.]+$/, '')}</strong><small>Archivo de audio local</small></span></button>
      <span className="track-meta">{formatBytes(track.size)}</span>
      <span className="track-actions">{onFavorite && <button className={`icon-button ${favorites.includes(track.sha256) ? 'is-active' : ''}`} title="Favorito local sincronizado" onClick={() => onFavorite(track)}><Heart size={16}/></button>}{onDelete && <button className="icon-button danger-button" title="Eliminar archivo local" onClick={() => onDelete(track.id)}><Trash2 size={16}/></button>}</span>
    </div>)}
  </div>;
}

export default function App() {
  const [page, setPage] = useState('listen');
  const [tracks, setTracks] = useState([]);
  const [libraryStats, setLibraryStats] = useState({ count: 0, bytes: 0 });
  const [localPlaylists, setLocalPlaylists] = useState([]);
  const [localHistory, setLocalHistory] = useState([]);
  const [selectedLocalPlaylistId, setSelectedLocalPlaylistId] = useState(null);
  const [localPlaylistForm, setLocalPlaylistForm] = useState({ title: '', description: '' });
  const lastLocalPlayRecorded = useRef(null);
  const playbackSessionRef = useRef(null);
  const player = useAudioPlayer(tracks);
  const [apiStatus, setApiStatus] = useState('Comprobando API…');
  const [query, setQuery] = useState('');
  const [catalogTab, setCatalogTab] = useState('songs');
  const [catalog, setCatalog] = useState({ songs: [], artists: [], albums: [], genres: [] });
  const [user, setUser] = useState(getCachedUser);
  const [authMode, setAuthMode] = useState('login');
  const [authForm, setAuthForm] = useState({ username: '', email: '', password: '', birthDate: '', countryCode: 'CHL' });
  const [profileForm, setProfileForm] = useState({ username: '', birthDate: '', countryCode: 'CHL' });
  const [playlists, setPlaylists] = useState([]);
  const [selectedPlaylist, setSelectedPlaylist] = useState(null);
  const [playlistForm, setPlaylistForm] = useState({ title: '', description: '', publicPlaylist: false });
  const [selectedPlaylistForm, setSelectedPlaylistForm] = useState({ title: '', description: '', publicPlaylist: false });
  const [favorites, setFavorites] = useState([]);
  const [history, setHistory] = useState([]);
  const [localServerTracks, setLocalServerTracks] = useState([]);
  const [localFavorites, setLocalFavorites] = useState([]);
  const [localServerHistory, setLocalServerHistory] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [plans, setPlans] = useState([]);
  const [membership, setMembership] = useState(null);
  const [cosmetics, setCosmetics] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [ranking, setRanking] = useState([]);
  const [rankingCountry, setRankingCountry] = useState('ALL');
  const [paymentMethods, setPaymentMethods] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [eligibility, setEligibility] = useState(null);
  const [membershipReport, setMembershipReport] = useState(null);
  const [activeUsersMetric, setActiveUsersMetric] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [fileInputKey, setFileInputKey] = useState(0);

  const notify = (text) => { setMessage(text); setError(''); window.setTimeout(() => setMessage(''), 3500); };
  const reportError = (err) => { setError(err?.message || 'Ocurrió un error inesperado.'); setMessage(''); };
  const refreshLibrary = async () => {
    const [saved, savedPlaylists, savedHistory] = await Promise.all([getLocalTracks(), getLocalPlaylists(), getLocalHistory()]);
    const stats = { count: saved.length, bytes: saved.reduce((sum, track) => sum + (track.size || 0), 0) };
    setTracks(saved); setLibraryStats(stats); setLocalPlaylists(savedPlaylists); setLocalHistory(savedHistory);
  };

  useEffect(() => {
    refreshLibrary().catch(reportError);
    api.get('/api/v1/health').then(() => { setApiStatus('API conectada'); })
      .catch(() => setApiStatus('API desconectada'));
    Promise.all([
      api.get('/api/v1/catalog/songs'), api.get('/api/v1/catalog/artists'),
      api.get('/api/v1/catalog/albums'), api.get('/api/v1/catalog/genres'),
      api.get('/api/v1/membership/plans'), api.get('/api/v1/gamification/cosmetics')
    ]).then(([songs, artists, albums, genres, membershipPlans, cosmeticList]) => {
      setCatalog({ songs, artists, albums, genres }); setPlans(membershipPlans); setCosmetics(cosmeticList);
    }).catch(reportError);
  }, []);

  useEffect(() => {
    const query = rankingCountry === 'ALL' ? '' : `?countryCode=${encodeURIComponent(rankingCountry)}`;
    api.get(`/api/v1/gamification/rankings${query}`).then(setRanking).catch(reportError);
  }, [rankingCountry]);

  useEffect(() => {
    if (!getToken()) return;
    api.get('/api/v1/users/me').then(setUser).catch(() => { clearSession(); setUser(null); });
  }, []);

  useEffect(() => {
    const current = player.currentTrack;
    const previous = playbackSessionRef.current;
    if (previous && (!player.playing || previous.track.id !== current?.id)) {
      const listenedSeconds = Math.max(0, Math.floor((Date.now() - previous.startedAt) / 1000));
      playbackSessionRef.current = null;
      if (user && listenedSeconds > 0) {
        (async () => {
          const prepared = await syncLocalLibrary([previous.track]);
          const hash = prepared[0]?.sha256;
          if (hash) {
            await api.post('/api/v1/users/me/local-history', { sha256: hash, listenedSeconds });
            setLocalServerHistory(await api.get('/api/v1/users/me/local-history'));
          }
        })().catch(reportError);
      }
    }
    if (!current) {
      lastLocalPlayRecorded.current = null;
      return;
    }
    if (player.playing && !playbackSessionRef.current) {
      playbackSessionRef.current = { track: current, startedAt: Date.now() };
      if (lastLocalPlayRecorded.current !== current.id) {
        lastLocalPlayRecorded.current = current.id;
        recordLocalPlay(current).then(() => getLocalHistory().then(setLocalHistory)).catch(() => {});
      }
    }
  }, [player.playing, player.currentTrack?.id, user?.id]);

  useEffect(() => {
    if (!user) { setPlaylists([]); setFavorites([]); setHistory([]); setMembership(null); setInventory([]); setDashboard(null); setPaymentMethods([]); setTransactions([]); setEligibility(null); setMembershipReport(null); setActiveUsersMetric(null); return; }
    loadAccountData();
  }, [user?.id]);

  async function loadAccountData() {
    try {
      const browserTracks = await getLocalTracks();
      if (browserTracks.length) await syncLocalLibrary(browserTracks);
      const [playlistList, favoriteList, historyList, currentMembership, ownedItems, stats, methods, paymentHistory, adultStatus, report, activeMetric, localTrackList, localFavoriteList, localHistoryList] = await Promise.all([
        api.get('/api/v1/playlists'), api.get('/api/v1/users/me/favorites'), api.get('/api/v1/users/me/history'),
        api.get('/api/v1/membership/me'), api.get('/api/v1/gamification/inventory'), api.get('/api/v1/users/me/dashboard'),
        api.get('/api/v1/payments/methods'), api.get('/api/v1/payments/transactions'),
        api.get('/api/v1/users/me/eligibility'), api.get('/api/v1/membership/report'), api.get('/api/v1/membership/metrics/active-users'),
        api.get('/api/v1/users/me/local-tracks'), api.get('/api/v1/users/me/local-favorites'), api.get('/api/v1/users/me/local-history')
      ]);
      setPlaylists(playlistList); setFavorites(favoriteList); setHistory(historyList);
      setLocalServerTracks(localTrackList); setLocalFavorites(localFavoriteList); setLocalServerHistory(localHistoryList);
      setMembership(currentMembership); setInventory(ownedItems); setDashboard(stats); setPaymentMethods(methods); setTransactions(paymentHistory);
      setEligibility(adultStatus); setMembershipReport(report); setActiveUsersMetric(activeMetric);
      setProfileForm({ username: user.username || '', birthDate: user.birthDate || '', countryCode: user.countryCode || 'CHL' });
      if (selectedPlaylist) {
        const refreshedSelection = playlistList.find(p => p.id === selectedPlaylist.id) || null;
        setSelectedPlaylist(refreshedSelection);
        if (refreshedSelection) setSelectedPlaylistForm({ title: refreshedSelection.title, description: refreshedSelection.description || '', publicPlaylist: refreshedSelection.publicPlaylist });
      }
    } catch (err) { reportError(err); }
  }

  async function syncLocalLibrary(sourceTracks = tracks) {
    if (!user || !sourceTracks.length) return [];
    const prepared = [];
    // Hash one file at a time to avoid holding several large audio Blobs in memory.
    for (const track of sourceTracks) prepared.push(await ensureLocalTrackHash(track.id));
    setTracks(await getLocalTracks());
    const payload = prepared.map(track => {
      const baseName = track.name.replace(/\.[^.]+$/, '').trim();
      const parts = baseName.split(/\s+-\s+/, 2);
      const hasArtistPrefix = parts.length === 2;
      return {
        sha256: track.sha256,
        fileName: limitUtf8(track.name, 255),
        title: limitUtf8(hasArtistPrefix ? parts[1].trim() : baseName, 200) || 'Audio local',
        artist: limitUtf8(hasArtistPrefix ? parts[0].trim() : '', 200),
        album: '',
        genre: '',
        mimeType: limitUtf8(track.type || 'application/octet-stream', 100),
        sizeBytes: track.size,
        durationSeconds: Number.isFinite(track.durationSeconds) ? Math.max(0, Math.floor(track.durationSeconds)) : null
      };
    });
    let synced = [];
    for (let index = 0; index < payload.length; index += 50) {
      synced = await api.post('/api/v1/users/me/local-tracks/sync', payload.slice(index, index + 50));
    }
    setLocalServerTracks(synced);
    return prepared;
  }

  async function handleAddFiles(event) {
    const files = [...(event.target.files || [])];
    if (!files.length) return;
    setBusy(true);
    try {
      const count = await saveLocalTracks(files);
      await refreshLibrary();
      if (user) await syncLocalLibrary(await getLocalTracks());
      notify(user ? `${count} archivo(s) guardado(s) localmente y sincronizado(s) como metadatos.` : `${count} archivo(s) guardado(s) en tu biblioteca local.`);
    } catch (err) { reportError(err); }
    finally { setBusy(false); setFileInputKey(key => key + 1); }
  }
  async function handleDeleteTrack(id) {
    try { if (player.currentTrack?.id === id) player.pause(); await deleteLocalTrack(id); await refreshLibrary(); notify('Canción eliminada del almacenamiento local.'); }
    catch (err) { reportError(err); }
  }
  async function createDevicePlaylist(event) {
    event.preventDefault();
    try {
      const created = await createLocalPlaylist(localPlaylistForm.title, localPlaylistForm.description);
      setLocalPlaylists(list => [created, ...list]); setSelectedLocalPlaylistId(created.id);
      setLocalPlaylistForm({ title: '', description: '' }); notify('Playlist local creada en este dispositivo.');
    } catch (err) { reportError(err); }
  }
  async function addDeviceTrack(playlistId, trackId) {
    try { await addTrackToLocalPlaylist(playlistId, trackId); setLocalPlaylists(await getLocalPlaylists()); notify('Canción agregada a la playlist local.'); }
    catch (err) { reportError(err); }
  }
  async function removeDeviceTrack(playlistId, trackId) {
    try { await removeTrackFromLocalPlaylist(playlistId, trackId); setLocalPlaylists(await getLocalPlaylists()); notify('Canción retirada de la playlist.'); }
    catch (err) { reportError(err); }
  }
  async function removeDevicePlaylist(playlistId) {
    try { await deleteLocalPlaylist(playlistId); setLocalPlaylists(await getLocalPlaylists()); if (selectedLocalPlaylistId === playlistId) setSelectedLocalPlaylistId(null); notify('Playlist local eliminada.'); }
    catch (err) { reportError(err); }
  }

  async function handleAuth(event) {
    event.preventDefault(); setBusy(true);
    try {
      const endpoint = authMode === 'login' ? '/api/v1/auth/login' : '/api/v1/auth/register';
      const payload = authMode === 'login'
        ? { email: authForm.email, password: authForm.password }
        : { username: authForm.username, email: authForm.email, password: authForm.password, birthDate: authForm.birthDate || null, countryCode: authForm.countryCode };
      const result = await api.post(endpoint, payload);
      saveSession(result.token, result.user); setUser(result.user); setAuthForm({ username: '', email: '', password: '', birthDate: '', countryCode: 'CHL' }); notify(authMode === 'login' ? 'Sesión iniciada.' : 'Cuenta creada correctamente.');
    } catch (err) { reportError(err); }
    finally { setBusy(false); }
  }
  async function logout() { try { await api.post('/api/v1/auth/logout', {}); } catch {} clearSession(); setUser(null); setSelectedPlaylist(null); notify('Sesión cerrada.'); }
  async function saveProfile(event) {
    event.preventDefault();
    try { const updated = await api.put('/api/v1/users/me', { ...profileForm, birthDate: profileForm.birthDate || null }); setUser(updated); localStorage.setItem('krisis-session-user', JSON.stringify(updated)); notify('Perfil actualizado.'); }
    catch (err) { reportError(err); }
  }
  async function createPlaylist(event) {
    event.preventDefault();
    try { const created = await api.post('/api/v1/playlists', { ...playlistForm, collaborative: false }); setPlaylists(list => [created, ...list]); setSelectedPlaylist(created); setSelectedPlaylistForm({ title: created.title, description: created.description || '', publicPlaylist: created.publicPlaylist }); setPlaylistForm({ title: '', description: '', publicPlaylist: false }); notify('Playlist creada.'); }
    catch (err) { reportError(err); }
  }
  async function removePlaylist(id) {
    try { await api.delete(`/api/v1/playlists/${id}`); setPlaylists(list => list.filter(item => item.id !== id)); if (selectedPlaylist?.id === id) setSelectedPlaylist(null); notify('Playlist eliminada.'); }
    catch (err) { reportError(err); }
  }
  async function addSongToPlaylist(playlistId, songId) {
    try { const updated = await api.post(`/api/v1/playlists/${playlistId}/songs/${songId}`, {}); setPlaylists(list => list.map(item => item.id === updated.id ? updated : item)); if (selectedPlaylist?.id === updated.id) setSelectedPlaylist(updated); notify('Canción añadida a la playlist.'); }
    catch (err) { reportError(err); }
  }
  async function addLocalTrackToCloudPlaylist(playlistId, trackId) {
    try {
      const track = (await syncLocalLibrary(await getLocalTracks())).find(item => item.id === trackId);
      if (!track?.sha256) throw new Error('No se pudo identificar el archivo local.');
      const updated = await api.post(`/api/v1/playlists/${playlistId}/local-tracks/${track.sha256}`, {});
      setPlaylists(list => list.map(item => item.id === updated.id ? updated : item));
      if (selectedPlaylist?.id === updated.id) setSelectedPlaylist(updated);
      notify('Canción local vinculada a la playlist sincronizada. Solo se guardaron sus metadatos.');
    } catch (err) { reportError(err); }
  }
  async function removeLocalTrackFromCloudPlaylist(playlistId, sha256) {
    try {
      const updated = await api.delete(`/api/v1/playlists/${playlistId}/local-tracks/${sha256}`);
      setPlaylists(list => list.map(item => item.id === updated.id ? updated : item));
      if (selectedPlaylist?.id === playlistId) setSelectedPlaylist(updated);
      notify('Referencia local retirada de la playlist. El archivo sigue en tu biblioteca.');
    } catch (err) { reportError(err); }
  }
  async function toggleLocalFavorite(track) {
    try {
      const prepared = await syncLocalLibrary([track]);
      const hash = prepared[0].sha256;
      const exists = localFavorites.some(item => item.sha256 === hash);
      if (exists) await api.delete(`/api/v1/users/me/local-favorites/${hash}`);
      else await api.post(`/api/v1/users/me/local-favorites/${hash}`, {});
      setLocalFavorites(await api.get('/api/v1/users/me/local-favorites'));
      notify(exists ? 'Canción retirada de favoritos.' : 'Canción agregada a favoritos.');
    } catch (err) { reportError(err); }
  }

  async function saveServerPlaylist(event) {
    event.preventDefault();
    if (!selectedPlaylist) return;
    try {
      const updated = await api.put(`/api/v1/playlists/${selectedPlaylist.id}`, {
        title: selectedPlaylistForm.title, description: selectedPlaylistForm.description,
        publicPlaylist: selectedPlaylistForm.publicPlaylist, collaborative: selectedPlaylist.collaborative
      });
      setPlaylists(list => list.map(item => item.id === updated.id ? updated : item));
      setSelectedPlaylist(updated);
      notify('Playlist actualizada.');
    } catch (err) { reportError(err); }
  }
  async function removeSongFromPlaylist(playlistId, songId) {
    try {
      const updated = await api.delete(`/api/v1/playlists/${playlistId}/songs/${songId}`);
      setPlaylists(list => list.map(item => item.id === playlistId ? updated : item));
      if (selectedPlaylist?.id === playlistId) setSelectedPlaylist(updated);
      notify('Canción retirada de la playlist.');
    } catch (err) { reportError(err); }
  }
  async function toggleFavorite(songId) {
    try {
      const exists = favorites.some(item => item.songId === songId);
      if (exists) await api.delete(`/api/v1/users/me/favorites/${songId}`);
      else await api.post(`/api/v1/users/me/favorites/${songId}`, {});
      setFavorites(await api.get('/api/v1/users/me/favorites'));
    } catch (err) { reportError(err); }
  }
  async function activatePlan(code) {
    try {
      let current;
      if (code === 'PREMIUM') {
        const checkout = await api.post('/api/v1/payments/checkout', { planCode: code, paymentMethodId: 'demo-test' });
        current = checkout.membership;
        setTransactions(list => [checkout.transaction, ...list]);
        notify(checkout.notice);
      } else {
        current = await api.post('/api/v1/membership/activate', { planCode: code });
        notify(`Plan ${current.planName} activado en modo demostración.`);
      }
      setMembership(current);
      const updated = await api.get('/api/v1/users/me'); setUser(updated);
    } catch (err) { reportError(err); }
  }
  async function buyCosmetic(id) {
    try { await api.post(`/api/v1/gamification/cosmetics/${id}/purchase`, {}); setInventory(await api.get('/api/v1/gamification/inventory')); notify('Recompensa agregada al inventario.'); }
    catch (err) { reportError(err); }
  }
  async function equipCosmetic(id) {
    try { await api.post(`/api/v1/gamification/cosmetics/${id}/equip`, {}); setInventory(await api.get('/api/v1/gamification/inventory')); notify('Cosmético equipado.'); }
    catch (err) { reportError(err); }
  }
  const filteredTracks = useMemo(() => tracks.filter(t => t.name.toLowerCase().includes(query.toLowerCase())), [tracks, query]);
  const filteredCatalog = useMemo(() => catalog.songs.filter(s => `${s.title} ${s.artist} ${s.album} ${s.genre}`.toLowerCase().includes(query.toLowerCase())), [catalog.songs, query]);
  const isFavorite = id => favorites.some(item => item.songId === id);
  const canEditSelectedPlaylist = Boolean(selectedPlaylist && user && selectedPlaylist.ownerId === user.id);

  function renderCatalogSong(song) {
    return <div className="catalog-row" key={song.id}>
      <div className="catalog-cover"><Music2 size={19}/></div>
      <div className="catalog-row-copy"><strong>{song.title}</strong><span>{song.artist} · {song.album}</span></div>
      <span className="catalog-genre">{song.genre}</span>
      <span className="muted-text">Metadatos de referencia · sin audio</span>
    </div>;
  }

  return <div className="app-shell">
    <aside className="sidebar">
      <button className="brand brand-button" onClick={() => setPage('listen')}><span className="brand-mark"><Disc3 size={22}/></span><span>KRISIS</span></button>
      <div className="nav-label">TU ESPACIO</div>
      <nav className="side-nav">{NAV.map(({ id, label, icon: Icon }) => <button key={id} className={`nav-item ${page === id ? 'active' : ''}`} onClick={() => setPage(id)}><Icon size={17}/><span>{label}</span></button>)}</nav>
      <div className="sidebar-note"><div className="note-icon"><Music2 size={18}/></div><strong>Tu música, a tu manera.</strong><p>Los archivos de audio se conservan en este navegador y no se envían a KRISIS API.</p></div>
      <div className="sidebar-status"><span className={`status-dot ${apiStatus === 'API conectada' ? 'online' : ''}`}/>{apiStatus}</div>
      {user && <button className="sidebar-logout" onClick={logout}><LogOut size={15}/> Cerrar sesión</button>}
    </aside>

    <main className="main-content">
      <header className="topbar"><div><span className="eyebrow">TU UNIVERSO MUSICAL</span><h1>{page === 'listen' ? 'Buenas vibras, siempre.' : NAV.find(n => n.id === page)?.label || 'KRISIS'}</h1></div><button className="user-chip" onClick={() => setPage('account')}><span className="avatar">{user?.username?.[0]?.toUpperCase() || 'K'}</span><span>{user?.username || 'Invitado'}</span><ChevronDown size={14}/></button></header>
      {(message || error) && <div className={`toast ${error ? 'toast-error' : ''}`} role="status"><span>{error || message}</span><button onClick={() => { setError(''); setMessage(''); }} aria-label="Cerrar aviso"><X size={15}/></button></div>}

      {page === 'listen' && <>
        <section className="welcome-card"><div className="welcome-copy"><span className="pill">KRISIS · LOCAL PLAYER</span><h2>La música que<br/>te acompaña.</h2><p>Tu colección personal, disponible incluso sin conexión.</p><button className="primary-button" onClick={() => setPage('library')}><Plus size={16}/> Abrir mi biblioteca</button></div><div className="welcome-art"><div className="art-disc"><div className="disc-center"><Music2 size={34}/></div></div><div className="art-orbit orbit-one"/><div className="art-orbit orbit-two"/></div></section>
        <section className="content-section"><div className="section-heading"><div><span className="eyebrow">TU COLECCIÓN</span><h2>Agregadas recientemente</h2></div><button className="text-action" onClick={() => setPage('library')}>Ver biblioteca <ArrowRight size={15}/></button></div>
          <TrackTable tracks={tracks.slice(0,5)} currentId={player.currentTrack?.id} onPlay={track => { player.selectTrack(track.id); }}/>
        </section>
        <section className="content-section"><div className="section-heading"><div><span className="eyebrow">DESCUBRE</span><h2>Del catálogo KRISIS</h2></div><button className="text-action" onClick={() => setPage('catalog')}>Explorar <ArrowRight size={15}/></button></div>
          <div className="featured-grid">{catalog.albums.slice(0,4).map(album => <button className="album-card" key={album.id} onClick={() => { setPage('catalog'); setCatalogTab('albums'); }}><div className="album-art"><Album size={25}/></div><strong>{album.title}</strong><span>{album.artist}</span></button>)}</div>
        </section>
      </>}

      {page === 'library' && <>
        <PageHeading eyebrow="AUDIO EN ESTE DISPOSITIVO" title="Mi biblioteca local" description={`${libraryStats.count} canciones · ${formatBytes(libraryStats.bytes)} almacenados en IndexedDB`} action={<label className="primary-button upload-button"><Plus size={16}/> Agregar canciones<input key={fileInputKey} type="file" accept="audio/*,.mp3,.wav,.flac,.m4a,.ogg,.aac" multiple hidden onChange={handleAddFiles}/></label>}/>
        <div className="notice-card"><ShieldCheck size={18}/><span>Tus archivos permanecen en tu navegador. No se cargan al servidor. Borrar los datos del sitio puede eliminar esta biblioteca.</span></div>
        <div className="section-toolbar"><div className="search-box"><Search size={16}/><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Buscar en tu biblioteca"/></div><span className="muted-text">{busy ? 'Guardando archivos…' : `${filteredTracks.length} resultado(s)`}</span></div>
        <TrackTable tracks={filteredTracks} currentId={player.currentTrack?.id} onPlay={track => player.selectTrack(track.id)} onDelete={handleDeleteTrack} onFavorite={user ? toggleLocalFavorite : null} favorites={localFavorites.map(item => item.sha256)}/>
        <section className="content-section"><div className="section-heading"><div><span className="eyebrow">PRIVADO EN ESTE NAVEGADOR</span><h2>Reproducidas recientemente</h2></div></div>
          {localHistory.length ? <div className="local-history-list">{localHistory.slice(0,6).map(item => <div className="mini-list-row" key={item.id}><Headphones size={15}/><span><strong>{item.title}</strong><small>{new Date(item.playedAt).toLocaleString()}</small></span></div>)}</div> : <p className="muted-text">Todavía no has reproducido archivos de esta biblioteca.</p>}
        </section>
      </>}

      {page === 'catalog' && <>
        <PageHeading eyebrow="CATÁLOGO DE METADATOS" title="Explora KRISIS" description="Descubre canciones, artistas, álbumes y géneros del catálogo musical de KRISIS."/>
        <div className="section-toolbar"><div className="search-box"><Search size={16}/><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Buscar título, artista o álbum"/></div><div className="tabs">{[['songs','Canciones'],['artists','Artistas'],['albums','Álbumes'],['genres','Géneros']].map(([id,label]) => <button key={id} className={catalogTab === id ? 'tab active' : 'tab'} onClick={() => setCatalogTab(id)}>{label}</button>)}</div></div>
        {catalogTab === 'songs' && <div className="catalog-list">{filteredCatalog.map(renderCatalogSong)}</div>}
        {catalogTab === 'artists' && <div className="entity-grid">{catalog.artists.filter(a => a.name.toLowerCase().includes(query.toLowerCase())).map(a => <article className="entity-card" key={a.id}><div className="entity-icon"><UserRound size={23}/></div><h3>{a.name} {a.verified && <BadgeCheck size={14} className="verified-icon"/>}</h3><p>{a.biography}</p><span>{a.albumCount} álbum(es) · {a.songCount} canciones</span></article>)}</div>}
        {catalogTab === 'albums' && <div className="featured-grid">{catalog.albums.filter(a => `${a.title} ${a.artist}`.toLowerCase().includes(query.toLowerCase())).map(a => <article className="album-card entity-card-album" key={a.id}><div className="album-art"><Album size={25}/></div><strong>{a.title}</strong><span>{a.artist}</span><small>{a.releaseDate || 'Fecha no informada'} · {a.songCount} canciones</small></article>)}</div>}
        {catalogTab === 'genres' && <div className="genre-grid">{catalog.genres.map(g => <button className="genre-card" key={g.id} onClick={() => { setCatalogTab('songs'); setQuery(g.name); }}><Music2 size={20}/><strong>{g.name}</strong><span>{g.songCount} canciones</span></button>)}</div>}
        <p className="muted-note">El catálogo contiene metadatos musicales. Para reproducir una canción, importa el archivo de audio correspondiente a tu biblioteca local.</p>
      </>}

      {page === 'playlists' && <>
        <PageHeading eyebrow="TUS COLECCIONES" title="Playlists" description="Puedes conservar listas privadas en este navegador o sincronizar playlists de cuenta con Oracle. En ambos casos, el audio se reproduce desde archivos locales."/>
        <form className="create-playlist-form" onSubmit={createDevicePlaylist}><input required maxLength="100" value={localPlaylistForm.title} onChange={e => setLocalPlaylistForm({ ...localPlaylistForm, title: e.target.value })} placeholder="Nombre de la playlist local"/><input maxLength="250" value={localPlaylistForm.description} onChange={e => setLocalPlaylistForm({ ...localPlaylistForm, description: e.target.value })} placeholder="Descripción (opcional)"/><button className="primary-button" type="submit"><Plus size={16}/> Crear playlist local</button></form>
        {localPlaylists.length ? <div className="playlist-layout"><div className="playlist-list">{localPlaylists.map(p => <button key={p.id} className={`playlist-item ${selectedLocalPlaylistId === p.id ? 'active' : ''}`} onClick={() => setSelectedLocalPlaylistId(p.id)}><span className="playlist-art"><ListMusic size={18}/></span><span><strong>{p.title}</strong><small>{p.trackIds?.length || 0} canciones · Este dispositivo</small></span></button>)}</div>
          <div className="playlist-detail">{(() => { const selected = localPlaylists.find(p => p.id === selectedLocalPlaylistId); if (!selected) return <EmptyState title="Selecciona una playlist" text="Elige una lista para administrar sus archivos locales."/>; const selectedTracks = (selected.trackIds || []).map(id => tracks.find(track => track.id === id)).filter(Boolean); const available = tracks.filter(track => !(selected.trackIds || []).includes(track.id)); return <><div className="playlist-detail-heading"><div><span className="eyebrow">PLAYLIST LOCAL</span><h2>{selected.title}</h2><p>{selected.description || 'Sin descripción'} · {selectedTracks.length} canción(es)</p></div><button className="icon-button danger-button" title="Eliminar playlist" onClick={() => removeDevicePlaylist(selected.id)}><Trash2 size={17}/></button></div>
            <div className="section-toolbar"><strong>Agregar desde tu biblioteca</strong></div>{available.length ? <div className="catalog-list compact-list">{available.map(track => <div className="catalog-row" key={track.id}><div className="catalog-cover"><Music2 size={16}/></div><div className="catalog-row-copy"><strong>{track.name.replace(/\.[^.]+$/, '')}</strong><span>{formatBytes(track.size)}</span></div><button className="secondary-button small-button" onClick={() => addDeviceTrack(selected.id, track.id)}><Plus size={14}/> Añadir</button></div>)}</div> : <p className="muted-text">No hay más archivos disponibles. Agrega canciones en Mi biblioteca.</p>}
            <div className="section-toolbar"><strong>Canciones de la playlist</strong></div>{selectedTracks.length ? selectedTracks.map(track => <div className="catalog-row" key={track.id}><button className="catalog-cover" onClick={() => player.selectTrack(track.id)}><Music2 size={16}/></button><div className="catalog-row-copy"><strong>{track.name.replace(/\.[^.]+$/, '')}</strong><span>Archivo local · {formatBytes(track.size)}</span></div><button className="icon-button danger-button" title="Quitar de playlist" onClick={() => removeDeviceTrack(selected.id, track.id)}><X size={15}/></button></div>) : <p className="muted-text">Esta playlist todavía no tiene canciones.</p>}</>; })()}</div></div> : <EmptyState title="Crea tu primera playlist" text="Tus playlists locales se guardarán junto con la biblioteca musical de este navegador."/>}
        {user && <section className="content-section">
          <div className="section-heading"><div><span className="eyebrow">SINCRONIZADAS CON ORACLE</span><h2>Playlists de tu cuenta</h2></div></div>
          <p className="muted-note">Oracle guarda el nombre, la privacidad y las referencias a tus archivos mediante su huella SHA-256. El audio permanece en IndexedDB y nunca se envía al servidor. En otro dispositivo tendrás que importar el mismo archivo para reproducirlo.</p>
          <form className="create-playlist-form" onSubmit={createPlaylist}><input required maxLength="100" value={playlistForm.title} onChange={e => setPlaylistForm({ ...playlistForm, title: e.target.value })} placeholder="Nombre de playlist sincronizada"/><input maxLength="250" value={playlistForm.description} onChange={e => setPlaylistForm({ ...playlistForm, description: e.target.value })} placeholder="Descripción (opcional)"/><label className="check-field"><input type="checkbox" checked={playlistForm.publicPlaylist} onChange={e => setPlaylistForm({ ...playlistForm, publicPlaylist: e.target.checked })}/> Pública</label><button className="secondary-button" type="submit"><Plus size={15}/> Crear playlist sincronizada</button></form>
          {playlists.length ? <div className="playlist-layout server-playlist-layout">
            <div className="playlist-list">{playlists.map(p => <div className={`playlist-item-wrap ${selectedPlaylist?.id === p.id ? 'active' : ''}`} key={p.id}>
              <button className={`playlist-item ${selectedPlaylist?.id === p.id ? 'active' : ''}`} onClick={() => { setSelectedPlaylist(p); setSelectedPlaylistForm({ title: p.title, description: p.description || '', publicPlaylist: p.publicPlaylist }); }}><span className="playlist-art"><ListMusic size={18}/></span><span><strong>{p.title}</strong><small>{p.localTrackHashes?.length || 0} archivo(s) local(es) · Oracle</small></span></button>
              {p.ownerId === user.id && <button className="icon-button danger-button playlist-delete" title={`Eliminar ${p.title}`} onClick={() => removePlaylist(p.id)}><Trash2 size={14}/></button>}
            </div>)}</div>
            <div className="playlist-detail">{selectedPlaylist ? <>
              <div className="playlist-detail-heading"><div><span className="eyebrow">PLAYLIST SINCRONIZADA</span><h2>{selectedPlaylist.title}</h2><p>{selectedPlaylist.localTrackHashes?.length || 0} archivo(s) local(es) vinculado(s)</p></div></div>
              {canEditSelectedPlaylist ? <><form className="playlist-edit-form" onSubmit={saveServerPlaylist}><input required maxLength="100" aria-label="Nombre de la playlist" value={selectedPlaylistForm.title} onChange={event => setSelectedPlaylistForm({ ...selectedPlaylistForm, title: event.target.value })}/><input maxLength="250" aria-label="Descripción de la playlist" placeholder="Descripción" value={selectedPlaylistForm.description} onChange={event => setSelectedPlaylistForm({ ...selectedPlaylistForm, description: event.target.value })}/><label className="check-field"><input type="checkbox" checked={Boolean(selectedPlaylistForm.publicPlaylist)} onChange={event => setSelectedPlaylistForm({ ...selectedPlaylistForm, publicPlaylist: event.target.checked })}/> Pública</label><button className="secondary-button small-button" type="submit">Guardar detalles</button></form>
              <div className="section-toolbar"><strong>Agregar desde mi biblioteca local</strong><select aria-label="Agregar archivo local a playlist" defaultValue="" onChange={event => { const trackId = event.target.value; if (trackId) addLocalTrackToCloudPlaylist(selectedPlaylist.id, trackId); event.target.value = ''; }}><option value="">Seleccionar archivo local…</option>{tracks.filter(track => track.sha256 && !(selectedPlaylist.localTrackHashes || []).includes(track.sha256)).map(track => <option value={track.id} key={track.id}>{track.name.replace(/\.[^.]+$/, '')}</option>)}</select></div>
              {tracks.length && tracks.some(track => !track.sha256) ? <p className="muted-text">Algunos archivos todavía deben sincronizar sus metadatos. Vuelve a iniciar sesión o impórtalos nuevamente para registrarlos.</p> : null}</> : <div className="notice-card"><ShieldCheck size={16}/><span>Playlist pública de otro usuario. Puedes consultar sus referencias, pero no modificarlas.</span></div>}
              <div className="catalog-list compact-list">{(selectedPlaylist.localTrackHashes || []).map(hash => { const track = tracks.find(item => item.sha256 === hash); const metadata = selectedPlaylist.localTracks?.find(item => item.sha256 === hash) || localServerTracks.find(item => item.sha256 === hash); const title = track ? track.name.replace(/\.[^.]+$/, '') : metadata?.title || 'Archivo local no disponible'; const artist = metadata?.artist || (track ? 'Archivo de tu biblioteca' : ''); return <div className="catalog-row" key={hash}><button className="catalog-cover" disabled={!track} onClick={() => track && player.selectTrack(track.id)} title={track ? 'Reproducir archivo local' : 'Importa el archivo para reproducirlo'}><Music2 size={16}/></button><div className="catalog-row-copy"><strong>{title}</strong><span>{track ? `Disponible en este dispositivo · ${formatBytes(track.size)}` : `${artist ? `${artist} · ` : ''}Importa el mismo archivo en este dispositivo para reproducirlo`}</span></div>{canEditSelectedPlaylist && <button className="icon-button danger-button" title="Quitar referencia de playlist" onClick={() => removeLocalTrackFromCloudPlaylist(selectedPlaylist.id, hash)}><X size={15}/></button>}</div>; })}{!selectedPlaylist.localTrackHashes?.length && <p className="muted-text">Esta playlist todavía no tiene archivos locales. Selecciónalos desde tu biblioteca.</p>}</div>
              {(selectedPlaylist.songIds || []).length > 0 && <p className="muted-note">Esta playlist conserva {selectedPlaylist.songIds.length} referencia(s) del catálogo académico anterior. Las nuevas canciones se agregarán únicamente desde tu biblioteca local.</p>}
            </> : <EmptyState title="Selecciona una playlist sincronizada" text="Elige una lista para vincular tus archivos locales."/>}</div>
          </div> : <p className="muted-text">Todavía no tienes playlists sincronizadas.</p>}
        </section>}
        {!user && <div className="notice-card"><CircleUserRound size={17}/><span>Inicia sesión para sincronizar metadatos de tu biblioteca, favoritos e historial y crear playlists vinculadas a tus archivos locales.</span><button className="text-action" onClick={() => setPage('account')}>Mi cuenta <ArrowRight size={14}/></button></div>}
      </>}
      {page === 'account' && <>
        <PageHeading eyebrow="TU PERFIL" title="Mi cuenta" description="Administra tu perfil, favoritos e historial de escucha."/>
        {!user ? <section className="auth-card"><div className="auth-tabs"><button className={authMode === 'login' ? 'active' : ''} onClick={() => setAuthMode('login')}>Iniciar sesión</button><button className={authMode === 'register' ? 'active' : ''} onClick={() => setAuthMode('register')}>Crear cuenta</button></div><form onSubmit={handleAuth} className="auth-form">{authMode === 'register' && <label>Nombre de usuario<input required maxLength="100" value={authForm.username} onChange={e => setAuthForm({ ...authForm, username: e.target.value })}/></label>}<label>Correo electrónico<input required type="email" value={authForm.email} onChange={e => setAuthForm({ ...authForm, email: e.target.value })}/></label><label>Contraseña<input required type="password" minLength="8" value={authForm.password} onChange={e => setAuthForm({ ...authForm, password: e.target.value })}/></label>{authMode === 'register' && <><label>Fecha de nacimiento<input type="date" value={authForm.birthDate} onChange={e => setAuthForm({ ...authForm, birthDate: e.target.value })}/></label><label>País<select value={authForm.countryCode} onChange={e => setAuthForm({ ...authForm, countryCode: e.target.value })}><option value="CHL">Chile</option><option value="ARG">Argentina</option><option value="MEX">México</option><option value="COL">Colombia</option><option value="ESP">España</option></select></label></>}<button className="primary-button full-button" type="submit" disabled={busy}>{busy ? 'Procesando…' : authMode === 'login' ? 'Iniciar sesión' : 'Crear cuenta'}</button></form><p className="muted-note">En modo Oracle, tu cuenta se guarda en la base de datos y la contraseña se almacena como hash. En modo demo, los datos se guardan temporalmente en memoria. Usa una contraseña de prueba.</p></section> : <>
          <div className="profile-layout"><section className="profile-card"><div className="profile-avatar">{user.username?.[0]?.toUpperCase() || 'K'}</div><div><h2>{user.username}</h2><p>{user.email}</p><span className="status-tag">{user.premium ? 'Plan Premium' : 'Plan Free'}</span></div></section><section className="stats-grid"><Stat value={dashboard?.totalListeningMinutes ?? 0} label="Minutos registrados"/><Stat value={dashboard?.favoriteCount ?? favorites.length} label="Favoritos"/><Stat value={dashboard?.playlistCount ?? playlists.length} label="Playlists"/></section></div>
          <div className="notice-card"><BadgeCheck size={18}/><span>Mayoría de edad (función PL/SQL): <strong>{eligibility ? (eligibility.adult ? 'Sí' : 'No / fecha pendiente') : 'No disponible'}</strong>. Porcentaje de usuarios activos en los últimos 30 días: <strong>{activeUsersMetric?.percentage ?? '—'}%</strong>.</span></div>
          <form className="profile-form" onSubmit={saveProfile}><h3>Datos de perfil</h3><label>Nombre de usuario<input required value={profileForm.username} onChange={e => setProfileForm({ ...profileForm, username: e.target.value })}/></label><label>Fecha de nacimiento<input type="date" value={profileForm.birthDate || ''} onChange={e => setProfileForm({ ...profileForm, birthDate: e.target.value })}/></label><label>País<select value={profileForm.countryCode} onChange={e => setProfileForm({ ...profileForm, countryCode: e.target.value })}><option value="CHL">Chile</option><option value="ARG">Argentina</option><option value="MEX">México</option><option value="COL">Colombia</option><option value="ESP">España</option></select></label><button className="primary-button" type="submit">Guardar cambios</button></form>
          <div className="two-column-sections"><section><h3>Favoritos de mi biblioteca local</h3>{localFavorites.length ? localFavorites.map(f => <div className="mini-list-row" key={f.sha256}><Heart size={15}/><span><strong>{f.title}</strong><small>{f.artist}</small></span><button className="icon-button" onClick={() => api.delete(`/api/v1/users/me/local-favorites/${f.sha256}`).then(() => api.get('/api/v1/users/me/local-favorites')).then(setLocalFavorites).catch(reportError)}><X size={14}/></button></div>) : <p className="muted-text">Todavía no tienes favoritos locales sincronizados.</p>}{favorites.length > 0 && <><h3>Favoritos del catálogo académico</h3>{favorites.map(f => <div className="mini-list-row" key={f.songId}><Heart size={15}/><span><strong>{f.title}</strong><small>{f.artist}</small></span></div>)}</>}</section><section><h3>Historial de archivos locales</h3>{localServerHistory.slice(0,8).length ? localServerHistory.slice(0,8).map(h => <div className="mini-list-row" key={h.id}><Headphones size={15}/><span><strong>{h.title}</strong><small>{h.artist} · {new Date(h.playedAt).toLocaleDateString()} · {h.listenedSeconds}s</small></span></div>) : <p className="muted-text">Todavía no hay reproducciones locales sincronizadas.</p>}{history.length > 0 && <><h3>Historial del catálogo académico</h3>{history.slice(0,5).map(h => <div className="mini-list-row" key={h.id}><Headphones size={15}/><span><strong>{h.title}</strong><small>{h.artist} · {new Date(h.playedAt).toLocaleDateString()}</small></span></div>)}</>}</section></div>
        </>}
      </>}

      {page === 'membership' && <>
        <PageHeading eyebrow="PLANES KRISIS" title="Elige tu experiencia" description="Toda la música y el catálogo son 100% gratuitos en Free y Premium. Premium mejora las oportunidades de obtener recompensas; no bloquea canciones ni cosméticos."/>
        {membership && <div className="notice-card"><BadgeCheck size={18}/><span>Tu plan actual: <strong>{membership.planName}</strong>. {membership.notice}</span></div>}
        {membershipReport && <div className="stats-grid"><Stat value={membershipReport.totalUsers} label="Usuarios registrados"/><Stat value={`${membershipReport.freePercentage}%`} label="Plan Free"/><Stat value={`${membershipReport.premiumPercentage}%`} label="Plan Premium"/></div>}
        <div className="plan-grid">{plans.map(plan => <article className={`plan-card ${plan.code === 'PREMIUM' ? 'premium-plan' : ''}`} key={plan.code}><span className="eyebrow">{plan.code === 'PREMIUM' ? 'MÁS BENEFICIOS' : 'PARA EMPEZAR'}</span><h2>{plan.name}</h2><p>{plan.description}</p><div className="plan-price">{plan.monthlyPrice === 0 ? 'Gratis' : `$${plan.monthlyPrice.toLocaleString('es-CL')}`}<small>{plan.monthlyPrice ? ` ${plan.currency} / mes` : ''}</small></div><ul>{plan.features.map(item => <li key={item}><Check size={15}/>{item}</li>)}</ul><button className={plan.code === 'PREMIUM' ? 'primary-button' : 'secondary-button'} disabled={!user || membership?.planCode === plan.code} onClick={() => activatePlan(plan.code)}>{!user ? 'Inicia sesión para elegir' : membership?.planCode === plan.code ? 'Plan actual' : plan.code === 'PREMIUM' ? 'Simular pago Premium' : 'Activar Free'}</button></article>)}</div>
        {user && <section className="content-section payment-section"><div className="section-heading"><div><span className="eyebrow">PAGOS</span><h2>Métodos y transacciones</h2></div></div><div className="notice-card"><BadgeCheck size={17}/><span>Esta etapa usa un método de prueba. No solicita datos de tarjeta ni realiza cargos reales.</span></div><div className="payment-method-row">{paymentMethods.map(method => <div className="mini-list-row" key={method.id}><ShieldCheck size={16}/><span><strong>{method.name}</strong><small>{method.type} · {method.notice}</small></span></div>)}</div><div className="transaction-list">{transactions.length ? transactions.map(transaction => <div className="transaction-row" key={transaction.id}><span><strong>{transaction.planName}</strong><small>{new Date(transaction.createdAt).toLocaleString('es-CL')} · {transaction.reference}</small></span><span className="transaction-amount">${transaction.amount.toLocaleString('es-CL')} {transaction.currency}</span><span className="status-tag">{transaction.status}</span></div>) : <p className="muted-text">Todavía no hay transacciones de demostración.</p>}</div></section>}
      </>}

      {page === 'community' && <>
        <PageHeading eyebrow="COMUNIDAD" title="Rankings de KRISIS" description="Clasificación calculada con los segundos de escucha registrados en tu cuenta, incluidos los archivos de tu biblioteca local."/>
        <div className="section-toolbar ranking-filter"><span className="muted-text">Filtrar clasificación por país</span><select value={rankingCountry} onChange={event => setRankingCountry(event.target.value)}><option value="ALL">Todos los países</option><option value="CHL">Chile</option><option value="ARG">Argentina</option><option value="MEX">México</option><option value="COL">Colombia</option><option value="ESP">España</option></select></div>
        <div className="ranking-card"><div className="ranking-head"><Trophy size={21}/><h2>Oyentes destacados</h2></div>{ranking.length ? ranking.map(r => <div className="ranking-row" key={`${r.position}-${r.username}`}><span className="ranking-position">{String(r.position).padStart(2,'0')}</span><span className="ranking-avatar">{r.username[0]?.toUpperCase()}</span><strong>{r.username}</strong><span className="country-pill">{r.countryCode}</span><span className="ranking-minutes">{r.listeningMinutes} min</span></div>) : <p className="muted-text">Todavía no hay estadísticas suficientes. Cuando reproduces archivos locales con sesión iniciada, KRISIS sincroniza únicamente su huella y los segundos escuchados; el audio permanece en tu dispositivo.</p>}</div>
        <p className="muted-note">Los rankings usan actividad registrada en Oracle. Para archivos personales se envían solo la huella SHA-256, metadatos descriptivos y segundos escuchados; nunca se envía el Blob ni el contenido de audio, que permanece en IndexedDB.</p>
      </>}

      {page === 'cosmetics' && <>
        <PageHeading eyebrow="PERSONALIZACIÓN" title="Cosméticos e inventario" description="Explora cosméticos disponibles para usuarios Free y Premium."/>
        {!user && <AuthPrompt onLogin={() => setPage('account')}/>}
        {user && <div className="inventory-strip"><strong>Tu inventario</strong><span>{inventory.length} artículo(s)</span>{inventory.map(item => <span className="inventory-chip" key={item.id} style={{'--cosmetic-color':item.colorHex}}>{item.cosmeticName}{item.equipped ? ' · Equipado' : ''}</span>)}</div>}
        <div className="cosmetic-grid">{cosmetics.map(c => { const owned = inventory.some(i => i.cosmeticId === c.id); return <article className="cosmetic-card" key={c.id}><div className="cosmetic-preview" style={{'--cosmetic-color':c.colorHex}}><Sparkles size={26}/></div><div><span className="eyebrow">{c.type} · DISPONIBLE PARA FREE Y PREMIUM</span><h3>{c.name}</h3><p>Disponible para ambos planes. Esta acción de demostración agrega el cosmético al inventario; las probabilidades automáticas de recompensa se definirán más adelante.</p></div>{user && <div className="cosmetic-actions">{owned ? <button className="secondary-button small-button" onClick={() => equipCosmetic(c.id)}>Equipar</button> : <button className="primary-button small-button" onClick={() => buyCosmetic(c.id)}>Obtener recompensa</button>}</div>}</article>; })}</div>
      </>}
    </main>
    <MusicPlayer player={player} tracks={tracks} onSelectTrack={track => player.selectTrack(track.id)}/>
  </div>;
}

function AuthPrompt({ onLogin }) { return <div className="auth-prompt"><CircleUserRound size={24}/><strong>Inicia sesión para continuar</strong><p>Necesitas una cuenta para administrar playlists y datos personales.</p><button className="primary-button" onClick={onLogin}>Ir a mi cuenta</button></div>; }
function Stat({ value, label }) { return <div className="stat-card"><strong>{value}</strong><span>{label}</span></div>; }
