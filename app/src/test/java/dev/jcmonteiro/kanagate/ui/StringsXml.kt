package dev.jcmonteiro.kanagate.ui

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Lê um strings.xml direto dos recursos. Chave do plural: "nome/quantidade". */
internal fun loadStrings(folder: String): Map<String, String> {
    val file = File("src/main/res/$folder/strings.xml")
    val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
    fun Element.children(tag: String) = getElementsByTagName(tag).let { l -> (0 until l.length).map { l.item(it) as Element } }
    val entries = root.children("string").map { it.getAttribute("name") to it.textContent } +
        root.children("plurals").flatMap { p ->
            p.children("item").map { p.getAttribute("name") + "/" + it.getAttribute("quantity") to it.textContent }
        }
    check(entries.map { it.first }.toSet().size == entries.size) { "chave repetida em $folder" }
    return entries.toMap()
}
