package mobi.mofokom.slee.xml;

import java.util.Iterator;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Iterable view of a DOM {@link NodeList}.
 *
 * @author wozza
 */
public class NodeListIterator implements Iterable<Node> {

    private final NodeList nl;

    public NodeListIterator(NodeList nl) {
        this.nl = nl;
    }

    @Override
    public Iterator<Node> iterator() {
        return new NodeListItr();
    }

    private class NodeListItr implements Iterator<Node> {

        int i = 0;

        @Override
        public boolean hasNext() {
            return i < nl.getLength();
        }

        @Override
        public Node next() {
            return nl.item(i++);
        }
    }
}
