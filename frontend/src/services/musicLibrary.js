const DB_NAME = 'krisis-local-library';
const DB_VERSION = 3;
const STORE = 'tracks';
const AUDIO_EXTENSIONS = /\.(mp3|wav|flac|m4a|aac|ogg|opus|weba|aiff|aif)$/i;

function openDatabase() {
  if (!('indexedDB' in globalThis)) return Promise.reject(new Error('Este navegador no dispone de IndexedDB.'));
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION);
    request.onupgradeneeded = () => {
      const db = request.result;
      const store = db.objectStoreNames.contains(STORE)
        ? request.transaction.objectStore(STORE)
        : db.createObjectStore(STORE, { keyPath: 'id' });
      if (!store.indexNames.contains('addedAt')) store.createIndex('addedAt', 'addedAt');
      if (!store.indexNames.contains('name')) store.createIndex('name', 'name');
      if (!db.objectStoreNames.contains('localPlaylists')) db.createObjectStore('localPlaylists', { keyPath: 'id' });
      if (!db.objectStoreNames.contains('playHistory')) {
        const history = db.createObjectStore('playHistory', { keyPath: 'id' });
        history.createIndex('playedAt', 'playedAt');
      }
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error || new Error('No se pudo abrir la biblioteca local.'));
    request.onblocked = () => reject(new Error('Cierra otras pestañas de KRISIS para actualizar la biblioteca local.'));
  });
}

export async function getLocalTracks() {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readonly');
    const request = tx.objectStore(STORE).getAll();
    request.onsuccess = () => resolve(request.result.sort((a, b) => (b.addedAt || '').localeCompare(a.addedAt || '')));
    request.onerror = () => reject(request.error || new Error('No se pudo leer la biblioteca.'));
    tx.oncomplete = () => db.close();
    tx.onerror = () => { db.close(); reject(tx.error); };
  });
}


/** Computes and persists a SHA-256 fingerprint locally. Only the 64-char hash and
 * descriptive metadata are sent to the API; the Blob never leaves IndexedDB. */
export async function ensureLocalTrackHash(trackId) {
  const db = await openDatabase();
  try {
    const track = await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, 'readonly');
      const request = tx.objectStore(STORE).get(trackId);
      request.onsuccess = () => resolve(request.result || null);
      request.onerror = () => reject(request.error || new Error('No se pudo leer el archivo local.'));
      tx.onerror = () => reject(tx.error || new Error('No se pudo leer el archivo local.'));
    });
    if (!track) throw new Error('El archivo ya no está disponible en esta biblioteca.');
    if (track.sha256) return track;
    if (!globalThis.crypto?.subtle) throw new Error('El navegador no permite calcular la huella segura del archivo. Abre KRISIS desde localhost o una conexión segura.');
    const bytes = await track.blob.arrayBuffer();
    const digest = await globalThis.crypto.subtle.digest('SHA-256', bytes);
    const sha256 = [...new Uint8Array(digest)].map(value => value.toString(16).padStart(2, '0')).join('');
    const updated = { ...track, sha256 };
    await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, 'readwrite');
      tx.objectStore(STORE).put(updated);
      tx.oncomplete = resolve;
      tx.onerror = () => reject(tx.error || new Error('No se pudo guardar la huella del archivo.'));
      tx.onabort = () => reject(tx.error || new Error('Se canceló la actualización de la biblioteca.'));
    });
    return updated;
  } finally {
    db.close();
  }
}

export async function saveLocalTracks(files) {
  const validFiles = [...files].filter(file => file && file.size > 0 && (file.type.startsWith('audio/') || AUDIO_EXTENSIONS.test(file.name)));
  if (!validFiles.length) throw new Error('No se encontraron archivos de audio compatibles.');
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readwrite');
    const store = tx.objectStore(STORE);
    for (const file of validFiles) {
      const id = `${file.name}-${file.size}-${file.lastModified}`;
      store.put({ id, name: file.name, size: file.size, type: file.type || 'application/octet-stream', addedAt: new Date().toISOString(), blob: file });
    }
    tx.oncomplete = () => { db.close(); resolve(validFiles.length); };
    tx.onerror = () => { const error = tx.error; db.close(); reject(error || new Error('No se pudieron guardar los archivos.')); };
    tx.onabort = () => { db.close(); reject(tx.error || new Error('La operación de guardado fue cancelada.')); };
  });
}

export async function deleteLocalTrack(id) {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction([STORE, 'localPlaylists'], 'readwrite');
    tx.objectStore(STORE).delete(id);
    const playlists = tx.objectStore('localPlaylists');
    const request = playlists.getAll();
    request.onsuccess = () => request.result.forEach(playlist => {
      if (playlist.trackIds?.includes(id)) {
        playlist.trackIds = playlist.trackIds.filter(trackId => trackId !== id);
        playlists.put(playlist);
      }
    });
    tx.oncomplete = () => { db.close(); resolve(); };
    tx.onerror = () => { db.close(); reject(tx.error || new Error('No se pudo eliminar la canción.')); };
  });
}

export async function getLocalPlaylists() {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('localPlaylists', 'readonly');
    const request = tx.objectStore('localPlaylists').getAll();
    request.onsuccess = () => resolve(request.result.sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || '')));
    request.onerror = () => reject(request.error || new Error('No se pudieron leer las playlists locales.'));
    tx.oncomplete = () => db.close();
    tx.onerror = () => { db.close(); reject(tx.error); };
  });
}

export async function createLocalPlaylist(title, description = '') {
  const db = await openDatabase();
  const playlist = { id: globalThis.crypto?.randomUUID?.() || `local-${Date.now()}-${Math.random().toString(16).slice(2)}`, title: title.trim(), description: description.trim(), createdAt: new Date().toISOString(), trackIds: [] };
  return new Promise((resolve, reject) => {
    const tx = db.transaction('localPlaylists', 'readwrite');
    tx.objectStore('localPlaylists').add(playlist);
    tx.oncomplete = () => { db.close(); resolve(playlist); };
    tx.onerror = () => { db.close(); reject(tx.error || new Error('No se pudo crear la playlist local.')); };
  });
}

export async function deleteLocalPlaylist(id) {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('localPlaylists', 'readwrite');
    tx.objectStore('localPlaylists').delete(id);
    tx.oncomplete = () => { db.close(); resolve(); };
    tx.onerror = () => { db.close(); reject(tx.error || new Error('No se pudo eliminar la playlist local.')); };
  });
}

export async function addTrackToLocalPlaylist(playlistId, trackId) {
  return updateLocalPlaylistTracks(playlistId, trackId, true);
}
export async function removeTrackFromLocalPlaylist(playlistId, trackId) {
  return updateLocalPlaylistTracks(playlistId, trackId, false);
}
async function updateLocalPlaylistTracks(playlistId, trackId, add) {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('localPlaylists', 'readwrite');
    const store = tx.objectStore('localPlaylists');
    const request = store.get(playlistId);
    request.onsuccess = () => {
      const playlist = request.result;
      if (!playlist) { tx.abort(); return; }
      const current = playlist.trackIds || [];
      playlist.trackIds = add ? [...new Set([...current, trackId])] : current.filter(id => id !== trackId);
      store.put(playlist);
    };
    tx.oncomplete = () => { db.close(); resolve(); };
    tx.onerror = () => { const error = tx.error; db.close(); reject(error || new Error('No se pudo actualizar la playlist.')); };
    tx.onabort = () => { db.close(); reject(new Error('La playlist local no existe o la operación fue cancelada.')); };
  });
}

export async function getLocalHistory() {
  const db = await openDatabase();
  return new Promise((resolve, reject) => {
    const tx = db.transaction('playHistory', 'readonly');
    const request = tx.objectStore('playHistory').getAll();
    request.onsuccess = () => resolve(request.result.sort((a, b) => (b.playedAt || '').localeCompare(a.playedAt || '')).slice(0, 100));
    request.onerror = () => reject(request.error || new Error('No se pudo leer el historial local.'));
    tx.oncomplete = () => db.close();
    tx.onerror = () => { db.close(); reject(tx.error); };
  });
}

export async function recordLocalPlay(track) {
  const db = await openDatabase();
  const entry = { id: globalThis.crypto?.randomUUID?.() || `play-${Date.now()}-${Math.random().toString(16).slice(2)}`, trackId: track.id, title: track.name.replace(/\.[^.]+$/, ''), playedAt: new Date().toISOString() };
  return new Promise((resolve, reject) => {
    const tx = db.transaction('playHistory', 'readwrite');
    const store = tx.objectStore('playHistory');
    store.add(entry);
    const all = store.getAll();
    all.onsuccess = () => {
      const sorted = all.result.sort((a, b) => (a.playedAt || '').localeCompare(b.playedAt || ''));
      sorted.slice(0, Math.max(0, sorted.length - 100)).forEach(old => store.delete(old.id));
    };
    tx.oncomplete = () => { db.close(); resolve(entry); };
    tx.onerror = () => { db.close(); reject(tx.error || new Error('No se pudo registrar la reproducción local.')); };
  });
}

export async function getLocalLibraryStats() {
  const tracks = await getLocalTracks();
  return { count: tracks.length, bytes: tracks.reduce((sum, track) => sum + (track.size || 0), 0) };
}
