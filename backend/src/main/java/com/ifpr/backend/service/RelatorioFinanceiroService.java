package com.ifpr.backend.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.backend.entity.Transacao;
import com.ifpr.backend.entity.enums.TipoTransacao;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

@Service
public class RelatorioFinanceiroService {

  private static final Color VERDE_ESCURO = new Color(11, 67, 50);
  private static final Color VERDE = new Color(32, 114, 89);
  private static final Color BORDA = new Color(220, 230, 226);
  private static final Color CINZA_CLARO = new Color(239, 246, 243);
  private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter EMISSAO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

  private final TransacaoService transacaoService;

  public RelatorioFinanceiroService(TransacaoService transacaoService) {
    this.transacaoService = transacaoService;
  }

  public byte[] gerar(Long usuarioId, UUID carteiraId, TipoTransacao tipo, Long categoriaId,
      LocalDate dataInicio, LocalDate dataFim) {
    List<Transacao> transacoes = transacaoService.buscarParaRelatorio(usuarioId, carteiraId, tipo,
      categoriaId, dataInicio, dataFim);

    BigDecimal receitas = somar(transacoes, TipoTransacao.RECEITA);
    BigDecimal despesas = somar(transacoes, TipoTransacao.DESPESA);
    Map<String, BigDecimal> porCategoria = resumirPorCategoria(transacoes);
    String carteira = carteiraId == null ? "Todas as carteiras"
      : transacaoService.buscarNomeCarteiraParaRelatorio(carteiraId, usuarioId);
    String periodo = dataInicio == null ? "Todo o período"
      : DATA.format(dataInicio) + " a " + DATA.format(dataFim);

    try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
      Document documento = new Document(PageSize.A4, 36, 36, 42, 42);
      PdfWriter.getInstance(documento, saida);
      documento.open();

      Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.WHITE);
      Font subtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, VERDE_ESCURO);
      Font normal = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(55, 75, 68));
      Font cabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

      PdfPTable faixa = new PdfPTable(1);
      faixa.setWidthPercentage(100);
      PdfPCell faixaCelula = new PdfPCell(new Phrase("Relatório financeiro", titulo));
      faixaCelula.setBackgroundColor(VERDE_ESCURO);
      faixaCelula.setPadding(16);
      faixaCelula.setBorder(0);
      faixa.addCell(faixaCelula);
      documento.add(faixa);

      PdfPTable informacoes = new PdfPTable(new float[] {1, 1});
      informacoes.setWidthPercentage(100);
      informacoes.setSpacingBefore(12);
      adicionarInfo(informacoes, "Carteira", carteira, subtitulo, normal);
      adicionarInfo(informacoes, "Período consultado", periodo, subtitulo, normal);
      adicionarInfo(informacoes, "Data de emissão", EMISSAO.format(LocalDateTime.now()), subtitulo, normal);
      adicionarInfo(informacoes, "Filtros", descreverFiltros(tipo, categoriaId), subtitulo, normal);
      documento.add(informacoes);

      PdfPTable totais = new PdfPTable(new float[] {1, 1, 1});
      totais.setWidthPercentage(100);
      totais.setSpacingBefore(12);
      adicionarTotal(totais, "Receitas", receitas, new Color(35, 127, 99), subtitulo, normal);
      adicionarTotal(totais, "Despesas", despesas, new Color(182, 63, 63), subtitulo, normal);
      adicionarTotal(totais, "Saldo do período", receitas.subtract(despesas), VERDE_ESCURO, subtitulo, normal);
      documento.add(totais);
      PdfPTable tabela = new PdfPTable(new float[] {1.2f, 2.5f, 1.7f, 1.1f, 1.5f});
      configurarTabela(tabela, "Transações", subtitulo, cabecalho,
        List.of("Data", "Descrição", "Categoria", "Tipo", "Valor"));
      if (transacoes.isEmpty()) {
        PdfPCell vazia = new PdfPCell(new Phrase("Nenhuma transação encontrada para os filtros selecionados.", normal));
        vazia.setColspan(5);
        vazia.setHorizontalAlignment(Element.ALIGN_CENTER);
        vazia.setPadding(12);
        tabela.addCell(vazia);
      } else {
        for (Transacao transacao : transacoes) {
          adicionarCelula(tabela, DATA.format(transacao.getData()), normal, false);
          adicionarCelula(tabela, textoOuPadrao(transacao.getDescricao(), "Sem descrição"), normal, false);
          adicionarCelula(tabela, transacao.getCategoria() == null ? "Sem categoria" : transacao.getCategoria().getNome(), normal, false);
          adicionarCelula(tabela, transacao.getTipo() == TipoTransacao.RECEITA ? "Receita" : "Despesa", normal, false);
          adicionarCelula(tabela, moeda(valorAssinado(transacao)), normal, true);
        }
      }
      documento.add(tabela);

      PdfPTable resumo = new PdfPTable(new float[] {3, 1.4f});
      configurarTabela(resumo, "Resumo por categoria", subtitulo, cabecalho,
        List.of("Categoria", "Saldo líquido"));
      resumo.setWidthPercentage(65);
      resumo.setHorizontalAlignment(Element.ALIGN_LEFT);
      if (porCategoria.isEmpty()) {
        adicionarCelula(resumo, "Nenhuma categoria encontrada", normal, false);
        adicionarCelula(resumo, moeda(BigDecimal.ZERO), normal, true);
      } else {
        porCategoria.forEach((categoria, valor) -> {
          adicionarCelula(resumo, categoria, normal, false);
          adicionarCelula(resumo, moeda(valor), normal, true);
        });
      }
      documento.add(resumo);
      documento.close();
      return saida.toByteArray();
    } catch (Exception erro) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível gerar o relatório.", erro);
    }
  }

  private BigDecimal somar(List<Transacao> transacoes, TipoTransacao tipo) {
    return transacoes.stream().filter(t -> t.getTipo() == tipo).map(Transacao::getValor)
      .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  private Map<String, BigDecimal> resumirPorCategoria(List<Transacao> transacoes) {
    Map<String, BigDecimal> resumo = new LinkedHashMap<>();
    for (Transacao transacao : transacoes) {
      String categoria = transacao.getCategoria() == null ? "Sem categoria" : transacao.getCategoria().getNome();
      resumo.merge(categoria, valorAssinado(transacao), BigDecimal::add);
    }
    return resumo;
  }

  private BigDecimal valorAssinado(Transacao transacao) {
    return transacao.getTipo() == TipoTransacao.RECEITA
      ? transacao.getValor() : transacao.getValor().negate();
  }

  private String descreverFiltros(TipoTransacao tipo, Long categoriaId) {
    String tipoTexto = tipo == null ? "Todos os tipos" : (tipo == TipoTransacao.RECEITA ? "Receitas" : "Despesas");
    String categoriaTexto = categoriaId == null ? "Todas as categorias"
      : transacaoService.buscarNomeCategoriaParaRelatorio(categoriaId);
    return tipoTexto + " · " + categoriaTexto;
  }

  private void adicionarInfo(PdfPTable tabela, String rotulo, String valor, Font destaque, Font normal) {
    PdfPCell celula = new PdfPCell();
    celula.addElement(new Phrase(rotulo, destaque));
    celula.addElement(new Phrase(valor, normal));
    celula.setPadding(8);
    celula.setBorderColor(Color.WHITE);
    celula.setBackgroundColor(CINZA_CLARO);
    tabela.addCell(celula);
  }

  private void adicionarTotal(PdfPTable tabela, String rotulo, BigDecimal valor, Color cor, Font destaque, Font normal) {
    PdfPCell celula = new PdfPCell();
    celula.addElement(new Phrase(rotulo, destaque));
    Font valorFonte = new Font(normal);
    valorFonte.setColor(cor);
    valorFonte.setSize(13);
    celula.addElement(new Phrase(moeda(valor), valorFonte));
    celula.setPadding(10);
    celula.setBorderColor(Color.WHITE);
    tabela.addCell(celula);
  }

  private void configurarTabela(PdfPTable tabela, String titulo, Font subtitulo, Font cabecalho,
      List<String> colunas) {
    tabela.setWidthPercentage(100);
    tabela.setSpacingBefore(16);
    tabela.setHeaderRows(2);
    tabela.setSplitLate(true);

    PdfPCell secao = new PdfPCell(new Phrase(titulo, subtitulo));
    secao.setColspan(colunas.size());
    secao.setBorder(0);
    secao.setPaddingTop(4);
    secao.setPaddingBottom(8);
    tabela.addCell(secao);

    for (int i = 0; i < colunas.size(); i++) {
      PdfPCell celula = new PdfPCell(new Phrase(colunas.get(i), cabecalho));
      celula.setBackgroundColor(VERDE);
      celula.setPadding(7);
      celula.setBorderColor(Color.WHITE);
      if (i == colunas.size() - 1) {
        celula.setHorizontalAlignment(Element.ALIGN_RIGHT);
      }
      tabela.addCell(celula);
    }
  }

  private void adicionarCelula(PdfPTable tabela, String texto, Font fonte, boolean direita) {
    PdfPCell celula = new PdfPCell(new Phrase(texto, fonte));
    celula.setPadding(6);
    celula.setBorderColor(BORDA);
    celula.setVerticalAlignment(Element.ALIGN_MIDDLE);
    celula.setHorizontalAlignment(direita ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
    tabela.addCell(celula);
  }

  private String moeda(BigDecimal valor) {
    return "R$ " + String.format(Locale.forLanguageTag("pt-BR"), "%,.2f", valor);
  }

  private String textoOuPadrao(String texto, String padrao) {
    return texto == null || texto.isBlank() ? padrao : texto;
  }
}
