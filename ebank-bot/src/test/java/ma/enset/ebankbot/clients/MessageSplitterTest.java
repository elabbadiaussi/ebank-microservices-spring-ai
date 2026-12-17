package ma.enset.ebankbot.clients;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MessageSplitterTest {

    @Test
    void keepsAShortMessageWhole() {
        assertThat(MessageSplitter.split("Bonjour", 10)).containsExactly("Bonjour");
    }

    @Test
    void cutsAtALineBreakWhenPossible() {
        assertThat(MessageSplitter.split("ligne 1\nligne 2", 10)).containsExactly("ligne 1", "ligne 2");
    }

    @Test
    void cutsAVeryLongLineAtTheLimit() {
        assertThat(MessageSplitter.split("abcdefghij", 4)).containsExactly("abcd", "efgh", "ij");
    }

    @Test
    void returnsNothingForAnEmptyAnswer() {
        assertThat(MessageSplitter.split(null, 10)).isEmpty();
    }
}
