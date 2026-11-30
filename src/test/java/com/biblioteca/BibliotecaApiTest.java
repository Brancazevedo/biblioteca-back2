package com.biblioteca;

import com.biblioteca.repository.AutorRepository;
import com.biblioteca.repository.LivroRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Year;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
        "biblioteca.seed=false"
})
@AutoConfigureMockMvc
class BibliotecaApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired LivroRepository livroRepository;
    @Autowired AutorRepository autorRepository;

    @BeforeEach
    void limparBanco() {
        livroRepository.deleteAll();
        autorRepository.deleteAll();
    }

    private long criarAutor(String nome) throws Exception {
        String json = String.format("{\"nome\":\"%s\",\"nacionalidade\":\"Brasileira\"}", nome);
        MvcResult r = mvc.perform(post("/api/autores").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private String livroJson(String titulo, String isbn, int ano, long autorId) {
        return String.format("{\"titulo\":\"%s\",\"isbn\":\"%s\",\"anoPublicacao\":%d,\"autorId\":%d}",
                titulo, isbn, ano, autorId);
    }

    private long criarLivro(String titulo, String isbn, int ano, long autorId) throws Exception {
        MvcResult r = mvc.perform(post("/api/livros").contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson(titulo, isbn, ano, autorId)))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void fluxoCompletoDeCrud() throws Exception {
        long autorId = criarAutor("Machado de Assis");
        long livroId = criarLivro("Dom Casmurro", "978-85-00000-01-1", 1899, autorId);

        // ISBN é armazenado normalizado (sem hífens)
        mvc.perform(get("/api/livros/" + livroId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value("9788500000011"))
                .andExpect(jsonPath("$.autorNome").value("Machado de Assis"));

        // contagem de livros por autor
        mvc.perform(get("/api/autores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalLivros").value(1));

        // atualização
        mvc.perform(put("/api/livros/" + livroId).contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson("Dom Casmurro (ed. revista)", "9788500000011", 1900, autorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Dom Casmurro (ed. revista)"))
                .andExpect(jsonPath("$.anoPublicacao").value(1900));

        mvc.perform(put("/api/autores/" + autorId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Machado\",\"nacionalidade\":\"Brasileira\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Machado"));

        // exclusão do livro e depois do autor
        mvc.perform(delete("/api/livros/" + livroId)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/autores/" + autorId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/autores/" + autorId)).andExpect(status().isNotFound());
    }

    @Test
    void buscaPorTituloIgnoraMaiusculas() throws Exception {
        long autorId = criarAutor("George Orwell");
        criarLivro("1984", "9780451524935", 1949, autorId);
        criarLivro("A Revolução dos Bichos", "9788500000035", 1945, autorId);

        mvc.perform(get("/api/livros").param("titulo", "revolução"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("A Revolução dos Bichos"));

        mvc.perform(get("/api/livros"))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void isbnDuplicadoRetorna409() throws Exception {
        long autorId = criarAutor("Autor Um");
        criarLivro("Livro A", "9780451524935", 2000, autorId);

        mvc.perform(post("/api/livros").contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson("Livro B", "978-0-451-52493-5", 2001, autorId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void anoFuturoRetorna400() throws Exception {
        long autorId = criarAutor("Autor Dois");
        int anoFuturo = Year.now().getValue() + 1;

        mvc.perform(post("/api/livros").contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson("Livro do Futuro", "9780451524935", anoFuturo, autorId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("ano atual")));
    }

    @Test
    void anoAtualEhAceito() throws Exception {
        long autorId = criarAutor("Autor Três");
        criarLivro("Livro Deste Ano", "9780451524935", Year.now().getValue(), autorId);
    }

    @Test
    void autorComLivrosNaoPodeSerExcluido() throws Exception {
        long autorId = criarAutor("Autor Quatro");
        criarLivro("Livro Protegido", "9780451524935", 1990, autorId);

        mvc.perform(delete("/api/autores/" + autorId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value(containsString("livros cadastrados")));
    }

    @Test
    void validacaoDeCamposRetornaErrosPorCampo() throws Exception {
        mvc.perform(post("/api/autores").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"nacionalidade\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.nacionalidade").exists());

        long autorId = criarAutor("Autor Cinco");
        mvc.perform(post("/api/livros").contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson("Livro", "123", 2000, autorId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.isbn").exists());
    }

    @Test
    void autorInexistenteRetorna404() throws Exception {
        mvc.perform(post("/api/livros").contentType(MediaType.APPLICATION_JSON)
                        .content(livroJson("Livro Órfão", "9780451524935", 2000, 9999)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/livros/9999")).andExpect(status().isNotFound());
    }

    @Test
    void corpoMalformadoERotaInexistente() throws Exception {
        mvc.perform(post("/api/autores").contentType(MediaType.APPLICATION_JSON).content("{ nao-e-json"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/livros/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/nao-existe")).andExpect(status().isNotFound());
    }

    @Test
    void exportacaoGeraArquivoJsonParaDownload() throws Exception {
        long autorId = criarAutor("Clarice Lispector");
        criarLivro("A Hora da Estrela", "9788500000042", 1977, autorId);

        mvc.perform(get("/api/livros/exportar"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("livros.json")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titulo").value("A Hora da Estrela"))
                .andExpect(jsonPath("$[0].isbn").value("9788500000042"))
                .andExpect(jsonPath("$[0].anoPublicacao").value(1977))
                .andExpect(jsonPath("$[0].autor").value("Clarice Lispector"));
    }
}
