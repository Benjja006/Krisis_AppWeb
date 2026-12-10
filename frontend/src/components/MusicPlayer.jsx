import { useState } from 'react';
import { ListMusic, Pause, Play, Repeat, Repeat1, Shuffle, SkipBack, SkipForward, Volume1, Volume2, VolumeX, X } from 'lucide-react';
import { formatTime } from '../hooks/useAudioPlayer';

export default function MusicPlayer({ player, tracks, onSelectTrack }) {
  const { audioRef, currentTrack, playing, currentTime, duration, volume, shuffle, repeat,
    togglePlay, next, previous, setVolume, seek, setShuffle, toggleRepeat, error } = player;
  const [queueOpen, setQueueOpen] = useState(false);
  return <>
    <audio ref={audioRef} preload="metadata" />
    {queueOpen && <aside className="queue-panel">
      <div className="queue-panel-head"><div><span className="eyebrow">REPRODUCCIÓN LOCAL</span><h3>Tu cola</h3></div><button className="icon-button" onClick={() => setQueueOpen(false)} aria-label="Cerrar cola"><X size={17}/></button></div>
      {tracks.length ? tracks.map((track, index) => <button key={track.id} className={`queue-item ${track.id === currentTrack?.id ? 'active' : ''}`} onClick={() => { onSelectTrack(track); setQueueOpen(false); }}><span>{String(index + 1).padStart(2,'0')}</span><span><strong>{track.name.replace(/\.[^.]+$/, '')}</strong><small>{track.id === currentTrack?.id ? 'Reproduciendo ahora' : 'Archivo local'}</small></span>{track.id === currentTrack?.id && <span className="queue-playing">●</span>}</button>) : <p className="muted-text">Agrega canciones para crear tu cola.</p>}
    </aside>}
    <footer className="player-bar">
      <div className="now-playing">
        <div className="mini-cover"><span>♫</span></div>
        <div className="now-playing-copy">
          <strong title={currentTrack?.name}>{currentTrack ? currentTrack.name.replace(/\.[^.]+$/, '') : 'Nada reproduciéndose'}</strong>
          <span>{currentTrack ? 'Biblioteca local · solo tú tienes el archivo' : 'Elige una canción para comenzar'}</span>
        </div>
      </div>
      <div className="player-center">
        <div className="player-buttons">
          <button className={`icon-button ${shuffle ? 'is-active' : ''}`} title="Aleatorio" aria-label="Aleatorio" aria-pressed={shuffle} onClick={() => setShuffle(v => !v)}><Shuffle size={16}/></button>
          <button className="icon-button" title="Anterior" aria-label="Anterior" onClick={previous} disabled={!tracks.length}><SkipBack size={18}/></button>
          <button className="play-button" aria-label={playing ? 'Pausar' : 'Reproducir'} onClick={togglePlay}><span>{playing ? <Pause size={17} fill="currentColor"/> : <Play size={17} fill="currentColor"/>}</span></button>
          <button className="icon-button" title="Siguiente" aria-label="Siguiente" onClick={next} disabled={!tracks.length}><SkipForward size={18}/></button>
          <button className={`icon-button ${repeat !== 'off' ? 'is-active' : ''}`} title={`Repetición: ${repeat === 'off' ? 'desactivada' : repeat === 'all' ? 'cola' : 'una canción'}`} aria-label="Cambiar repetición" aria-pressed={repeat !== 'off'} onClick={toggleRepeat}>{repeat === 'one' ? <Repeat1 size={17}/> : <Repeat size={17}/>}</button>
        </div>
        <div className="progress-row">
          <span>{formatTime(currentTime)}</span>
          <input aria-label="Progreso de canción" className="progress-slider" type="range" min="0" max={duration || 0} step="0.1" value={Math.min(currentTime, duration || 0)} onChange={e => seek(e.target.value)} disabled={!duration} style={{'--progress': `${duration ? (currentTime / duration) * 100 : 0}%`}} />
          <span>{formatTime(duration)}</span>
        </div>
        {error && <span className="player-error" role="status">{error}</span>}
      </div>
      <div className="player-volume">
        {volume === 0 ? <VolumeX size={17}/> : volume < 0.5 ? <Volume1 size={17}/> : <Volume2 size={17}/>}
        <input aria-label="Volumen" type="range" min="0" max="1" step="0.01" value={volume} onChange={e => setVolume(e.target.value)} className="volume-slider" style={{'--progress': `${volume * 100}%`}}/>
        <button className={`icon-button queue-toggle ${queueOpen ? 'is-active' : ''}`} title="Ver cola" aria-label="Ver cola" aria-expanded={queueOpen} onClick={() => setQueueOpen(value => !value)}><ListMusic size={17}/><span>{tracks.length}</span></button>
      </div>
    </footer>
  </>;
}
