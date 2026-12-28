import os, re, glob, traceback
from yt_dlp import YoutubeDL

def download_media(url, kind, quality, outdir):
    url = (url or "").strip()
    if not re.match(r"^https?://", url, re.I):
        return {"ok": False, "error": "حط رابط صحيح يبدأ بـ http أو https"}
    os.makedirs(outdir, exist_ok=True)
    before = set(glob.glob(os.path.join(outdir, "*")))
    if kind == "audio":
        # Audio-only source format; MP3 transcoding needs FFmpeg and is not claimed here.
        fmt = "bestaudio[ext=m4a]/bestaudio[ext=mp3]/bestaudio"
    else:
        cap = {"best": None, "1080":1080, "720":720, "480":480}.get(quality, None)
        if cap:
            fmt = f"best[height<={cap}][ext=mp4]/best[height<={cap}]/best[ext=mp4]/best"
        else:
            fmt = "best[ext=mp4]/best"
    opts = {
        "outtmpl": os.path.join(outdir, "%(title).80s [%(id)s].%(ext)s"),
        "format": fmt,
        "noplaylist": True,
        "quiet": True,
        "no_warnings": True,
        "restrictfilenames": True,
        "retries": 3,
        "socket_timeout": 30,
        "max_filesize": 1024*1024*1024,
    }
    try:
        with YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url, download=True)
            requested = info.get("requested_downloads") or []
            candidates = []
            for item in requested:
                fp = item.get("filepath")
                if fp and os.path.isfile(fp): candidates.append(fp)
            if not candidates:
                candidates = [p for p in glob.glob(os.path.join(outdir, "*")) if p not in before and os.path.isfile(p)]
            if not candidates:
                candidates = [p for p in glob.glob(os.path.join(outdir, "*")) if os.path.isfile(p)]
            if not candidates:
                return {"ok":False, "error":"الموقع لم يرجع ملفاً قابلاً للتنزيل."}
            path = max(candidates, key=os.path.getmtime)
            return {"ok":True, "path":path, "title":info.get("title") or os.path.basename(path)}
    except Exception as e:
        msg = str(e).strip().splitlines()[0] if str(e).strip() else "فشل التحميل"
        return {"ok":False, "error":msg[:240]}
