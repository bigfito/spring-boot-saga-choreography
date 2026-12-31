// The server renders every page and every step. This script only sets the pace and listens for new steps.

const order = document.querySelector('[data-order]');
if (order) {
    watchOrder(order);
}

const saga = document.querySelector('[data-saga]');
if (saga) {
    playSaga(saga);
}

/** Keeps the ticket, the button and the expected ending up to date with the chosen seats. */
function watchOrder(form) {
    const price = Number(form.dataset.price);
    const limit = Number(form.dataset.limit);
    const submit = form.querySelector('[data-submit]');
    const label = form.querySelector('[data-order-label]');

    form.addEventListener('change', () => {
        // A taken seat is only requested to see its ending. Choosing seats by hand leaves it.
        form.querySelectorAll('.seat:not(.free) input').forEach(seat => {
            seat.checked = false;
            seat.disabled = true;
        });
        form.elements.outage.value = 'false';

        const seats = [...form.querySelectorAll('[name=seatIds]:checked')].map(seat => seat.value);
        const amount = seats.length * price;
        form.querySelector('[data-order-seats]').textContent = seats.join(' ') || '0';
        form.querySelector('[data-order-amount]').textContent = amount;
        label.textContent = seats.length === 1 ? label.dataset.one : label.dataset.many;
        submit.disabled = seats.length === 0;
        submit.textContent = seats.length ? submit.dataset.book.replace('{0}', amount) : submit.dataset.empty;

        const expected = amount > limit ? 'DECLINED' : 'SUCCESS';
        form.querySelectorAll('[data-ending]').forEach(ending => {
            if (ending.dataset.ending === expected) {
                ending.setAttribute('aria-current', 'true');
                form.querySelector('p[data-hint]').textContent = ending.dataset.hint;
            } else {
                ending.removeAttribute('aria-current');
            }
        });
    });
}

/** The real saga takes about two seconds: the page shows it in slow motion, step by step. */
function playSaga(root) {
    const PACE = 2600;
    const url = root.dataset.saga;
    const announcement = document.querySelector('[data-announcement]');
    let playing = !location.search.includes('step=') && !matchMedia('(prefers-reduced-motion: reduce)').matches;
    let available = 0;
    let shownAt = Date.now();
    let timer;
    let lastRequest = 0;

    const stepOnScreen = () => Number(root.firstElementChild.dataset.step);
    let wanted = stepOnScreen();

    async function show(number) {
        wanted = number;
        const request = ++lastRequest;
        const response = await fetch(`${url}/steps/${number}`);
        if (!response.ok || request !== lastRequest) {
            return;
        }
        const html = await response.text();
        const details = root.querySelector('[data-go=details]').checked;
        const focused = root.contains(document.activeElement) && document.activeElement.dataset.go;
        const moved = number !== stepOnScreen();
        root.innerHTML = html;
        root.querySelector('[data-go=details]').checked = details;
        if (focused) {
            (root.querySelector(`[data-go=${focused}]`) ?? root.querySelector('.controls a')).focus();
        }
        if (moved) {
            shownAt = Date.now();
            announcement.textContent = root.querySelector('.story').textContent.trim();
        }
        refresh();
    }

    function refresh() {
        const pause = root.querySelector('[data-go=pause]');
        if (pause) {
            pause.hidden = false;
            pause.textContent = playing ? pause.dataset.pause : pause.dataset.play;
        }
        clearTimeout(timer);
        if (playing && wanted < available) {
            timer = setTimeout(() => show(wanted + 1), Math.max(0, PACE - (Date.now() - shownAt)));
        }
    }

    root.addEventListener('click', event => {
        const control = event.target.closest('[data-go]');
        if (control?.dataset.go === 'pause') {
            playing = !playing;
            refresh();
        } else if (control?.dataset.to) {
            event.preventDefault();
            playing = false;
            show(Number(control.dataset.to));
        }
    });

    const events = new EventSource(`${url}/events`);
    events.onmessage = ({ data }) => {
        const { steps, finished } = JSON.parse(data);
        available = Math.max(available, steps);
        if (finished) {
            events.close();
        }
        show(wanted);
    };
    refresh();
}
