package com.scholarmate.admin;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CsvTest {

    @Test
    void formulasAreShownAsText() {
        assertThat(Csv.cell("=HYPERLINK(\"http://x\")")).isEqualTo("\"'=HYPERLINK(\"\"http://x\"\")\"");
        assertThat(Csv.cell("+91 98")).isEqualTo("'+91 98");
        assertThat(Csv.cell("-2+3")).isEqualTo("'-2+3");
        assertThat(Csv.cell("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(Csv.cell("\tcmd")).isEqualTo("'\tcmd");
    }

    @Test
    void quotesCommasAndLineBreaks() {
        assertThat(Csv.cell("a, b")).isEqualTo("\"a, b\"");
        assertThat(Csv.cell("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(Csv.cell("two\nlines")).isEqualTo("\"two\nlines\"");
        assertThat(Csv.cell(null)).isEmpty();
        assertThat(Csv.cell(-5)).isEqualTo("-5");
        assertThat(Csv.cell("₹12,000")).isEqualTo("\"₹12,000\"");
    }

    @Test
    void startsWithByteOrderMarkAndUsesCrLf() {
        assertThat(new Csv().row("a", 1).row("b", 2).toString()).isEqualTo("\uFEFFa,1\r\nb,2\r\n");
    }
}
