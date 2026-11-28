export function compressImageToDataUrl(file, maxDim = 1100, quality = 0.82) {
    return new Promise((resolve, reject) => {
        if (!file || !file.type || !file.type.startsWith('image/')) {
            reject(new Error('Invalid image file'));
            return;
        }
        const reader = new FileReader();
        reader.onerror = () => reject(new Error('Failed to read file'));
        reader.onload = (e) => {
            const img = new Image();
            img.onerror = () => reject(new Error('Invalid image'));
            img.onload = () => {
                let { width, height } = img;
                if (width > maxDim || height > maxDim) {
                    if (width >= height) {
                        height = Math.round((height * maxDim) / width);
                        width = maxDim;
                    } else {
                        width = Math.round((width * maxDim) / height);
                        height = maxDim;
                    }
                }
                const canvas = document.createElement('canvas');
                canvas.width = width;
                canvas.height = height;
                const ctx = canvas.getContext('2d');
                ctx.drawImage(img, 0, 0, width, height);
                resolve(canvas.toDataURL('image/jpeg', quality));
            };
            img.src = e.target.result;
        };
        reader.readAsDataURL(file);
    });
}

export function avatarFallback(name = 'S', bg = '#1877F2') {
    const clean = (name || 'S').trim();
    const parts = clean.split(/\s+/);
    const initials = (parts.length > 1
        ? (parts[0][0] || '') + (parts[parts.length - 1][0] || '')
        : clean.slice(0, 2)
    ).toUpperCase();

    const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 80 80"><rect width="80" height="80" rx="40" fill="${bg}"/><text x="50%" y="54%" dominant-baseline="middle" text-anchor="middle" fill="#ffffff" font-family="Nunito, sans-serif" font-weight="800" font-size="30">${initials.replace(/[<>&"']/g, '')}</text></svg>`;
    return 'data:image/svg+xml;utf8,' + encodeURIComponent(svg);
}

export function formatTimeAgo(isoString, locale = 'fr') {
    if (!isoString) return '';
    const date = new Date(isoString);
    if (isNaN(date.getTime())) return '';

    const diffSec = Math.round((date.getTime() - Date.now()) / 1000);
    const absSec = Math.abs(diffSec);

    try {
        const rtf = new Intl.RelativeTimeFormat(locale === 'ar' ? 'ar' : (locale === 'en' ? 'en' : 'fr'), {
            numeric: 'auto',
        });
        if (absSec < 60) return rtf.format(diffSec, 'second');
        const diffMin = Math.round(diffSec / 60);
        if (Math.abs(diffMin) < 60) return rtf.format(diffMin, 'minute');
        const diffHr = Math.round(diffMin / 60);
        if (Math.abs(diffHr) < 24) return rtf.format(diffHr, 'hour');
        const diffDay = Math.round(diffHr / 24);
        if (Math.abs(diffDay) < 30) return rtf.format(diffDay, 'day');
        return date.toLocaleDateString(locale);
    } catch (e) {
        return date.toLocaleString();
    }
}
