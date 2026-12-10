import { useCallback, useEffect, useMemo, useRef, useState } from 'react';

const DEFAULT_VOLUME = 0.8;

export function formatTime(seconds) {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const total = Math.floor(seconds);
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
}

export function useAudioPlayer(tracks) {
  const audioRef = useRef(null);
  const tracksRef = useRef(tracks);
  const currentIdRef = useRef(null);
  const shouldPlayRef = useRef(false);
  const objectUrlRef = useRef(null);
  const advanceRef = useRef(() => {});
  const shuffledQueueRef = useRef([]);
  const [currentId, setCurrentId] = useState(null);
  const [playing, setPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolumeState] = useState(() => {
    try {
      const stored = localStorage.getItem('krisis-player-volume');
      if (stored === null) return DEFAULT_VOLUME;
      const saved = Number(stored);
      return Number.isFinite(saved) && saved >= 0 && saved <= 1 ? saved : DEFAULT_VOLUME;
    } catch { return DEFAULT_VOLUME; }
  });
  const [shuffle, setShuffle] = useState(false);
  const [repeat, setRepeat] = useState('off');
  const [error, setError] = useState('');
  const currentTrack = useMemo(() => tracks.find(track => track.id === currentId) || null, [tracks, currentId]);
  const currentIndex = tracks.findIndex(track => track.id === currentId);

  useEffect(() => { tracksRef.current = tracks; }, [tracks]);
  useEffect(() => { currentIdRef.current = currentId; }, [currentId]);

  const play = useCallback(async () => {
    const audio = audioRef.current;
    if (!audio) return;
    if (!currentIdRef.current && tracksRef.current.length) {
      const first = tracksRef.current[0];
      shouldPlayRef.current = true;
      currentIdRef.current = first.id;
      setCurrentId(first.id);
      setPlaying(false);
      return;
    }
    try { shouldPlayRef.current = true; await audio.play(); setPlaying(true); setError(''); }
    catch { shouldPlayRef.current = false; setPlaying(false); setError('El navegador no pudo reproducir este formato de audio.'); }
  }, []);

  const pause = useCallback(() => {
    shouldPlayRef.current = false;
    audioRef.current?.pause();
    setPlaying(false);
  }, []);

  const selectTrack = useCallback((id, autoplay = true) => {
    if (!tracksRef.current.some(track => track.id === id)) return;
    if (currentIdRef.current === id) {
      if (autoplay) {
        shouldPlayRef.current = true;
        audioRef.current?.play().then(() => setPlaying(true)).catch(() => {
          setPlaying(false); setError('El navegador no pudo reproducir este formato de audio.');
        });
      }
      return;
    }
    shouldPlayRef.current = autoplay;
    shuffledQueueRef.current = [];
    currentIdRef.current = id;
    setCurrentId(id);
    setPlaying(false);
    setCurrentTime(0);
    setDuration(0);
    setError('');
  }, []);

  const next = useCallback((fromEnded = false) => {
    const list = tracksRef.current;
    if (!list.length) return;
    const currentId = currentIdRef.current;
    const index = list.findIndex(track => track.id === currentId);

    if (shuffle && list.length > 1) {
      let queue = shuffledQueueRef.current.filter(id => id !== currentId && list.some(track => track.id === id));
      if (!queue.length) {
        if (fromEnded && repeat !== 'all') {
          const audio = audioRef.current;
          if (audio) { audio.pause(); audio.currentTime = 0; }
          shouldPlayRef.current = false;
          setCurrentTime(0);
          setPlaying(false);
          return;
        }
        queue = list.filter(track => track.id !== currentId).map(track => track.id);
        for (let i = queue.length - 1; i > 0; i -= 1) {
          const j = Math.floor(Math.random() * (i + 1));
          [queue[i], queue[j]] = [queue[j], queue[i]];
        }
      }
      const [nextId, ...remaining] = queue;
      shuffledQueueRef.current = remaining;
      selectTrack(nextId, true);
      return;
    }

    if (index >= 0 && index < list.length - 1) { selectTrack(list[index + 1].id, true); return; }
    if (repeat === 'all' && list.length) { selectTrack(list[0].id, true); return; }

    if (fromEnded) {
      const audio = audioRef.current;
      if (audio) { audio.pause(); audio.currentTime = 0; }
      shouldPlayRef.current = false;
      setCurrentTime(0);
      setPlaying(false);
    } else {
      const audio = audioRef.current;
      if (audio) { audio.pause(); audio.currentTime = 0; }
      shouldPlayRef.current = false;
      setCurrentTime(0);
      setPlaying(false);
    }
  }, [repeat, selectTrack, shuffle]);

  const previous = useCallback(() => {
    const audio = audioRef.current;
    if (audio && audio.currentTime > 3) { audio.currentTime = 0; setCurrentTime(0); return; }
    const list = tracksRef.current;
    if (!list.length) return;
    const index = list.findIndex(track => track.id === currentIdRef.current);
    const previousIndex = index > 0 ? index - 1 : repeat === 'all' ? list.length - 1 : 0;
    selectTrack(list[previousIndex].id, true);
  }, [repeat, selectTrack]);

  useEffect(() => { advanceRef.current = next; }, [next]);

  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return undefined;
    const onTime = () => setCurrentTime(audio.currentTime || 0);
    const onDuration = () => setDuration(Number.isFinite(audio.duration) ? audio.duration : 0);
    const onPlay = () => setPlaying(true);
    const onPause = () => setPlaying(false);
    const onError = () => { setPlaying(false); setError('No se pudo decodificar este archivo de audio.'); };
    const onEnded = () => {
      if (repeat === 'one') { audio.currentTime = 0; audio.play().catch(() => pause()); }
      else advanceRef.current();
    };
    audio.addEventListener('timeupdate', onTime);
    audio.addEventListener('durationchange', onDuration);
    audio.addEventListener('loadedmetadata', onDuration);
    audio.addEventListener('play', onPlay);
    audio.addEventListener('pause', onPause);
    audio.addEventListener('error', onError);
    audio.addEventListener('ended', onEnded);
    audio.volume = volume;
    return () => {
      audio.removeEventListener('timeupdate', onTime);
      audio.removeEventListener('durationchange', onDuration);
      audio.removeEventListener('loadedmetadata', onDuration);
      audio.removeEventListener('play', onPlay);
      audio.removeEventListener('pause', onPause);
      audio.removeEventListener('error', onError);
      audio.removeEventListener('ended', onEnded);
    };
  }, [pause, repeat, volume]);

  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return undefined;
    if (objectUrlRef.current) { URL.revokeObjectURL(objectUrlRef.current); objectUrlRef.current = null; }
    if (!currentTrack) {
      audio.pause(); audio.removeAttribute('src'); audio.load(); setPlaying(false); setCurrentTime(0); setDuration(0);
      return undefined;
    }
    const url = URL.createObjectURL(currentTrack.blob);
    objectUrlRef.current = url;
    audio.src = url;
    audio.load();
    if (shouldPlayRef.current) audio.play().catch(() => { shouldPlayRef.current = false; setPlaying(false); setError('El navegador no pudo reproducir este formato de audio.'); });
    return () => {
      audio.pause();
      if (objectUrlRef.current === url) { URL.revokeObjectURL(url); objectUrlRef.current = null; }
    };
  }, [currentId]);

  useEffect(() => {
    if (currentId && !tracks.some(track => track.id === currentId)) {
      pause(); setCurrentId(null); currentIdRef.current = null;
    }
  }, [currentId, pause, tracks]);

  const setVolume = useCallback(value => {
    const numericValue = Number(value);
    if (!Number.isFinite(numericValue)) return;
    const nextVolume = Math.min(1, Math.max(0, numericValue));
    setVolumeState(nextVolume);
    if (audioRef.current) audioRef.current.volume = nextVolume;
    try { localStorage.setItem('krisis-player-volume', String(nextVolume)); } catch { /* La reproducción no debe fallar si el almacenamiento está bloqueado. */ }
  }, []);
  const seek = useCallback(value => {
    if (!audioRef.current || !Number.isFinite(duration)) return;
    audioRef.current.currentTime = Math.max(0, Math.min(duration, Number(value)));
    setCurrentTime(audioRef.current.currentTime);
  }, [duration]);
  const toggleRepeat = () => setRepeat(value => value === 'off' ? 'all' : value === 'all' ? 'one' : 'off');
  const togglePlay = () => playing ? pause() : play();

  return { audioRef, currentTrack, currentIndex, playing, currentTime, duration, volume, shuffle, repeat, error,
    play, pause, togglePlay, selectTrack, next, previous, setVolume, seek, setShuffle, toggleRepeat };
}
