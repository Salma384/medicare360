const filters = document.querySelector('#filters');
let pending;
filters.addEventListener('submit', async event => {
    if (event.submitter?.name !== 'refresh') return;
    event.preventDefault();
    pending?.abort();
    pending = new AbortController();
    const url = new URL(location.href);
    url.search = new URLSearchParams(new FormData(filters));
    url.searchParams.set('lang',document.documentElement.lang);
    const error = filters.querySelector('output');
    try {
        const reply = await fetch(url+'&refresh=true', { signal: pending.signal });
        const page = new DOMParser().parseFromString(await reply.text(), 'text/html');
        if (!reply.ok || !page.querySelector('.dash-grid')) throw Error();
        for (const key of ['.dash-meta','.dash-grid','.fallback-charts'])
            document.querySelector(key).replaceWith(page.querySelector(key));
        history.replaceState(null,'',url);
        document.querySelectorAll('.lang-switch a').forEach(link=>{
            const target=new URL(url);
            target.searchParams.set('lang',link.textContent.trim().toLowerCase());
            link.href=target.href;
        });
        error.hidden = true;
        window.dispatchEvent(new Event('dashboard:update'));
    } catch (ex) {
        if (ex.name !== 'AbortError') error.hidden = false;
    }
});
