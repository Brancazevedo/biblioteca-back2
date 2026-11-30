(() => {
    'use strict';

    const estado = { autores: [], termoBusca: '' };
    const $ = (seletor) => document.querySelector(seletor);

    // ---------- utilidades ----------

    // Cria elementos usando nós de texto (evita injeção de HTML).
    function el(tag, props = {}, ...filhos) {
        const e = document.createElement(tag);
        for (const [chave, valor] of Object.entries(props)) {
            if (chave === 'class') e.className = valor;
            else if (chave.startsWith('on')) e.addEventListener(chave.slice(2), valor);
            else e.setAttribute(chave, valor);
        }
        for (const filho of filhos) e.append(filho);
        return e;
    }

    class ApiError extends Error {
        constructor(status, corpo) {
            super((corpo && corpo.mensagem) || `Erro ${status}`);
            this.status = status;
            this.campos = (corpo && corpo.campos) || null;
        }
    }

    async function api(caminho, opcoes = {}) {
        let res;
        try {
            res = await fetch('/api' + caminho, {
                headers: { 'Content-Type': 'application/json' },
                ...opcoes
            });
        } catch {
            throw new ApiError(0, { mensagem: 'Não foi possível conectar ao servidor.' });
        }
        const texto = await res.text();
        let corpo = null;
        if (texto) {
            try { corpo = JSON.parse(texto); } catch { corpo = null; }
        }
        if (!res.ok) throw new ApiError(res.status, corpo);
        return corpo;
    }

    let timerToast;
    function toast(mensagem, erro = false) {
        const t = $('#toast');
        t.textContent = mensagem;
        t.classList.toggle('erro-toast', erro);
        t.classList.add('visivel');
        clearTimeout(timerToast);
        timerToast = setTimeout(() => t.classList.remove('visivel'), 3500);
    }

    function mostrarErro(nome, e) {
        const box = $('#erro-' + nome);
        box.replaceChildren(el('div', {}, e.message));
        if (e.campos) {
            const ul = el('ul');
            for (const msg of Object.values(e.campos)) ul.append(el('li', {}, msg));
            box.append(ul);
        }
        box.hidden = false;
    }

    function limparErro(nome) {
        const box = $('#erro-' + nome);
        box.hidden = true;
        box.replaceChildren();
    }

    function formatarIsbn(isbn) {
        if (/^\d{13}$/.test(isbn)) {
            return `${isbn.slice(0, 3)}-${isbn.slice(3, 4)}-${isbn.slice(4, 9)}-${isbn.slice(9, 12)}-${isbn.slice(12)}`;
        }
        return isbn;
    }

    // ---------- abas ----------

    function trocarAba(nome) {
        document.querySelectorAll('.aba').forEach((b) =>
            b.classList.toggle('ativa', b.dataset.aba === nome));
        $('#secao-livros').hidden = nome !== 'livros';
        $('#secao-autores').hidden = nome !== 'autores';
    }

    // ---------- autores ----------

    async function carregarAutores() {
        try {
            estado.autores = await api('/autores');
            renderAutores();
        } catch (e) {
            toast(e.message, true);
        }
    }

    function renderAutores() {
        const tbody = $('#tbody-autores');
        tbody.replaceChildren();
        $('#vazio-autores').hidden = estado.autores.length > 0;

        for (const a of estado.autores) {
            tbody.append(el('tr', {},
                el('td', {}, a.nome),
                el('td', {}, a.nacionalidade),
                el('td', {}, String(a.totalLivros)),
                el('td', {}, el('div', { class: 'acoes' },
                    el('button', { type: 'button', class: 'btn secundario pequeno', onclick: () => abrirAutor(a) }, 'Editar'),
                    el('button', { type: 'button', class: 'btn perigo pequeno', onclick: () => excluirAutor(a) }, 'Excluir')
                ))
            ));
        }
    }

    function abrirAutor(autor) {
        limparErro('autor');
        $('#dlg-autor-titulo').textContent = autor ? 'Editar autor' : 'Novo autor';
        $('#autor-id').value = autor ? autor.id : '';
        $('#autor-nome').value = autor ? autor.nome : '';
        $('#autor-nacionalidade').value = autor ? autor.nacionalidade : '';
        $('#dlg-autor').showModal();
        $('#autor-nome').focus();
    }

    async function salvarAutor(ev) {
        ev.preventDefault();
        const id = $('#autor-id').value;
        const corpo = {
            nome: $('#autor-nome').value,
            nacionalidade: $('#autor-nacionalidade').value
        };
        try {
            await api(id ? `/autores/${id}` : '/autores', {
                method: id ? 'PUT' : 'POST',
                body: JSON.stringify(corpo)
            });
            $('#dlg-autor').close();
            toast(id ? 'Autor atualizado.' : 'Autor cadastrado.');
            await carregarAutores();
            await carregarLivros(); // o nome do autor pode ter mudado
        } catch (e) {
            mostrarErro('autor', e);
        }
    }

    async function excluirAutor(autor) {
        if (!confirm(`Excluir o autor "${autor.nome}"?`)) return;
        try {
            await api(`/autores/${autor.id}`, { method: 'DELETE' });
            toast('Autor excluído.');
            await carregarAutores();
        } catch (e) {
            toast(e.message, true); // ex.: autor com livros (409)
        }
    }

    // ---------- livros ----------

    async function carregarLivros() {
        const consulta = estado.termoBusca ? `?titulo=${encodeURIComponent(estado.termoBusca)}` : '';
        try {
            renderLivros(await api('/livros' + consulta));
        } catch (e) {
            toast(e.message, true);
        }
    }

    function renderLivros(livros) {
        const tbody = $('#tbody-livros');
        tbody.replaceChildren();
        $('#vazio-livros').hidden = livros.length > 0;

        for (const l of livros) {
            tbody.append(el('tr', {},
                el('td', {}, l.titulo),
                el('td', { class: 'mono' }, formatarIsbn(l.isbn)),
                el('td', {}, String(l.anoPublicacao)),
                el('td', {}, l.autorNome),
                el('td', {}, el('div', { class: 'acoes' },
                    el('button', { type: 'button', class: 'btn secundario pequeno', onclick: () => abrirLivro(l) }, 'Editar'),
                    el('button', { type: 'button', class: 'btn perigo pequeno', onclick: () => excluirLivro(l) }, 'Excluir')
                ))
            ));
        }
    }

    function preencherSelectAutores(selecionado) {
        const select = $('#livro-autor');
        select.replaceChildren(el('option', { value: '' },
            estado.autores.length ? 'Selecione o autor…' : 'Cadastre um autor primeiro'));
        for (const a of estado.autores) {
            const opt = el('option', { value: String(a.id) }, a.nome);
            if (selecionado === a.id) opt.selected = true;
            select.append(opt);
        }
    }

    function abrirLivro(livro) {
        limparErro('livro');
        $('#dlg-livro-titulo').textContent = livro ? 'Editar livro' : 'Novo livro';
        $('#livro-id').value = livro ? livro.id : '';
        $('#livro-titulo').value = livro ? livro.titulo : '';
        $('#livro-isbn').value = livro ? livro.isbn : '';
        $('#livro-ano').value = livro ? livro.anoPublicacao : '';
        preencherSelectAutores(livro ? livro.autorId : null);
        $('#dlg-livro').showModal();
        $('#livro-titulo').focus();
    }

    async function salvarLivro(ev) {
        ev.preventDefault();
        const id = $('#livro-id').value;
        const ano = $('#livro-ano').value;
        const autor = $('#livro-autor').value;
        const corpo = {
            titulo: $('#livro-titulo').value,
            isbn: $('#livro-isbn').value,
            anoPublicacao: ano === '' ? null : Number(ano),
            autorId: autor === '' ? null : Number(autor)
        };
        try {
            await api(id ? `/livros/${id}` : '/livros', {
                method: id ? 'PUT' : 'POST',
                body: JSON.stringify(corpo)
            });
            $('#dlg-livro').close();
            toast(id ? 'Livro atualizado.' : 'Livro cadastrado.');
            await carregarLivros();
            await carregarAutores(); // atualiza a contagem de livros por autor
        } catch (e) {
            mostrarErro('livro', e);
        }
    }

    async function excluirLivro(livro) {
        if (!confirm(`Excluir o livro "${livro.titulo}"?`)) return;
        try {
            await api(`/livros/${livro.id}`, { method: 'DELETE' });
            toast('Livro excluído.');
            await carregarLivros();
            await carregarAutores();
        } catch (e) {
            toast(e.message, true);
        }
    }

    // ---------- exportação ----------

    async function exportarJson() {
        try {
            const res = await fetch('/api/livros/exportar');
            if (!res.ok) throw new ApiError(res.status, null);
            const blob = await res.blob();
            const url = URL.createObjectURL(blob);
            const a = el('a', { href: url, download: 'livros.json' });
            document.body.append(a);
            a.click();
            a.remove();
            URL.revokeObjectURL(url);
            toast('Arquivo livros.json gerado.');
        } catch {
            toast('Falha ao exportar a lista de livros.', true);
        }
    }

    // ---------- inicialização ----------

    function iniciar() {
        document.querySelectorAll('.aba').forEach((b) =>
            b.addEventListener('click', () => trocarAba(b.dataset.aba)));

        document.querySelectorAll('[data-fechar]').forEach((b) =>
            b.addEventListener('click', () => document.getElementById(b.dataset.fechar).close()));

        $('#btn-novo-livro').addEventListener('click', () => abrirLivro(null));
        $('#btn-novo-autor').addEventListener('click', () => abrirAutor(null));
        $('#btn-exportar').addEventListener('click', exportarJson);
        $('#form-livro').addEventListener('submit', salvarLivro);
        $('#form-autor').addEventListener('submit', salvarAutor);

        let timerBusca;
        $('#busca-titulo').addEventListener('input', (ev) => {
            clearTimeout(timerBusca);
            timerBusca = setTimeout(() => {
                estado.termoBusca = ev.target.value.trim();
                carregarLivros();
            }, 250);
        });

        carregarAutores().then(carregarLivros);
    }

    iniciar();
})();
