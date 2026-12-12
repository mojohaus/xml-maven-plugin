/*
 * Copyright 2006 The Apache Software Foundation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.codehaus.mojo.xml.test;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import org.apache.maven.api.plugin.testing.MojoExtension;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.logging.Log;
import org.apache.xalan.processor.TransformerFactoryImpl;
import org.codehaus.mojo.xml.TransformMojo;
import org.codehaus.mojo.xml.transformer.TransformationSet;
import org.codehaus.plexus.components.io.filemappers.FileExtensionMapper;
import org.codehaus.plexus.util.FileUtils;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Test case for the {@link TransformMojo}.
 */
class TransformMojoTest extends AbstractXmlMojoTestCase {
    @Override
    protected String getGoal() {
        return "transform";
    }

    /**
     * Common code for the it4, it6 and it10 test projects.
     * @param pDir The tests base directory.
     * @param pTargetFile Name (not path) of the transformations output file.
     * @throws Exception The test failed.
     */
    void runTestIt4(String pDir, String pTargetFile) throws Exception {
        TransformMojo mojo = (TransformMojo) newMojo(pDir);
        mojo.execute();
        Document doc1 = parse(new File(fixture(pDir), "xml/doc1.xml"));
        doc1.normalize();
        Document doc2 = parse(new File(fixture(pDir), "target/generated-resources/xml/xslt/" + pTargetFile));
        doc2.normalize();
        Element doc1Element = doc1.getDocumentElement();
        assertEquals("doc1", doc1Element.getLocalName());
        assertNull(doc1Element.getNamespaceURI());
        Element doc2Element = doc2.getDocumentElement();
        assertEquals("doc2", doc2Element.getLocalName());
        assertNull(doc2Element.getNamespaceURI());
        Node text1 = doc1Element.getFirstChild();
        assertNotNull(text1);
        assertNull(text1.getNextSibling());
        assertEquals(Node.TEXT_NODE, text1.getNodeType());
        Node text2 = doc2Element.getFirstChild();
        assertNotNull(text2);
        assertNull(text2.getNextSibling());
        assertEquals(Node.TEXT_NODE, text2.getNodeType());
        assertEquals(text1.getNodeValue(), text2.getNodeValue());
    }

    /**
     * Builds the it4 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it4() throws Exception {
        runTestIt4("src/test/it4", "doc1.xml");
    }

    /**
     * A transformation set whose directory is missing is skipped on request, with a message at info level (#57).
     * @throws Exception The test failed.
     */
    @Test
    void skipsMissingBaseDirectory() throws Exception {
        TransformMojo mojo = (TransformMojo) newMojo("src/test/skip-missing-transform");
        Log log = mock(Log.class);
        mojo.setLog(log);

        mojo.execute();

        verify(log).info(contains("xml-not-here"));
        verify(log, never()).warn(anyString());
    }

    /**
     * A missing directory still fails the build unless the skip is requested (#57).
     * @throws Exception The test failed.
     */
    @Test
    void failsOnMissingBaseDirectoryByDefault() throws Exception {
        TransformMojo mojo = (TransformMojo) newMojo("src/test/skip-missing-transform");
        MojoExtension.setVariableValueToObject(mojo, "skipIfMissingBaseDirectory", false);

        assertThrows(MojoExecutionException.class, mojo::execute);
    }

    /**
     * The test projects run on a copy below {@code target}, so what they generate stays out of {@code src/test}, which
     * the source release archives (#155).
     * @throws Exception The test failed.
     */
    @Test
    void runsOnCopyOutsideSourceTree() throws Exception {
        TransformMojo mojo = (TransformMojo) newMojo("src/test/it4");
        File basedir = (File) MojoExtension.getVariableValueFromObject(mojo, "basedir");
        assertTrue(
                basedir.getAbsoluteFile()
                        .toPath()
                        .startsWith(new File("target/test-fixtures")
                                .getAbsoluteFile()
                                .toPath()),
                "Unexpected project directory: " + basedir);
    }

    /**
     * Builds the it5 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it5() throws Exception {
        final String dir = "src/test/it5";
        runTest(dir);
        Document doc1 = parse(new File(fixture(dir), "xml/doc1.xml"));
        doc1.normalize();
        Document doc2 = parse(new File(fixture(dir), "target/generated-resources/xml/xslt/doc1.xml"));
        doc2.normalize();
        Element doc1Element = doc1.getDocumentElement();
        assertEquals("doc1", doc1Element.getLocalName());
        assertNull(doc1Element.getNamespaceURI());
        Element doc2Element = doc2.getDocumentElement();
        assertEquals("doc2", doc2Element.getLocalName());
        assertNull(doc2Element.getNamespaceURI());
        Node text1 = doc1Element.getFirstChild();
        assertNotNull(text1);
        assertNull(text1.getNextSibling());
        assertEquals(Node.TEXT_NODE, text1.getNodeType());
        Node text2 = doc2Element.getFirstChild();
        assertNotNull(text2);
        assertNull(text2.getNextSibling());
        assertEquals(Node.TEXT_NODE, text2.getNodeType());
        assertEquals("parameter passed in", text2.getNodeValue());
    }

    /**
     * An empty parameter value reaches the plugin as null and must be passed on as an empty string (#157).
     * @throws Exception The test failed.
     */
    @Test
    void emptyParameterValue() throws Exception {
        final String dir = "src/test/empty-parameter";
        runTest(dir);
        Document doc = parse(new File(fixture(dir), "target/generated-resources/xml/xslt/doc1.xml"));
        assertEquals("[]", doc.getDocumentElement().getTextContent());
    }

    /**
     * Builds the it6 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it6() throws Exception {
        FileExtensionMapper fileExtensionMapper = new FileExtensionMapper();
        fileExtensionMapper.setTargetExtension(".fo");
        runTestIt4("src/test/it6", "doc1.fo");
    }

    private String read(File file) throws IOException {
        final StringBuilder sb = new StringBuilder();
        final Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
        final char[] buffer = new char[4096];
        for (; ; ) {
            final int res = reader.read(buffer);
            if (res == -1) {
                break;
            }
            if (res > 0) {
                sb.append(buffer, 0, res);
            }
        }
        reader.close();
        return sb.toString();
    }

    /**
     * Builds the it7 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it7() throws Exception {
        final File dir = fixture("src/test/it7");
        final File target = new File(dir, "target/generated-resources/xml/xslt/doc1.xml");
        TransformMojo mojo = (TransformMojo) newMojo("src/test/it7");
        FileUtils.fileDelete(target.getPath());
        mojo.execute();
        String result = read(target);
        assertFalse(result.startsWith("<?xml"));
        mojo = (TransformMojo) newMojo("src/test/it7");
        TransformationSet[] transformationSets =
                (TransformationSet[]) MojoExtension.getVariableValueFromObject(mojo, "transformationSets");
        transformationSets[0].getOutputProperties()[0].setValue("no");
        FileUtils.fileDelete(target.getPath());
        mojo.execute();
        result = read(target);
        assertTrue(result.startsWith("<?xml"));
    }

    private String eval(Node contextNode, String str)
            throws TransformerException, NoSuchMethodException, IllegalAccessException, InvocationTargetException {
        final String xsl = "<xsl:stylesheet version='1.0' xmlns:xsl='http://www.w3.org/1999/XSL/Transform'>\n"
                + "<xsl:template match='*'>\n" + "<xsl:value-of select='" + str + "'/>\n" + "</xsl:template>\n"
                + "</xsl:stylesheet>\n";
        final StringWriter sw = new StringWriter();
        final Transformer t = TransformMojo.newTransformerFactory(
                        TransformerFactoryImpl.class.getName(), getClass().getClassLoader())
                .newTransformer(new StreamSource(new StringReader(xsl)));
        t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        t.transform(new DOMSource(contextNode), new StreamResult(sw));
        return sw.toString();
    }

    /**
     * Builds the it8 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it8() throws Exception {
        final String dir = "src/test/it8";
        runTest(dir);
        Document doc1 = parse(new File(fixture(dir), "target/generated-resources/xml/xslt/doc1.xml"));

        assertEquals("SAXON 8.7 from Saxonica", eval(doc1, "/root/vendor"));
        assertEquals("http://www.saxonica.com/", eval(doc1, "/root/vendor-url"));
        assertEquals("2.0", eval(doc1, "/root/version"));
    }

    /**
     * Builds the it10 test project.
     * @throws Exception The test failed.
     */
    @Test
    void it10() throws Exception {
        runTestIt4("src/test/it10", "doc1.xml");
    }

    /**
     * Builds the it11 test project, tests in-place modification.
     * @throws Exception The test failed.
     */
    @Test
    void it11() throws Exception {
        String projectPath = "src/test/it11";
        File projectDirectory = fixture(projectPath);
        File targetDirectory = new File(projectDirectory, "target");
        if (targetDirectory.exists()) {
            FileUtils.cleanDirectory(targetDirectory);
        }
        File xmlInputDirectory = new File(projectDirectory, "xml");
        File xmlOutputDirectory = new File(targetDirectory, "generated-resources/xml/xslt");
        /* copy to target since that is in an SCM-ignored directory */
        FileUtils.copyDirectory(xmlInputDirectory, xmlOutputDirectory, "*.xml", null);

        TransformMojo mojo = (TransformMojo) newMojo(projectPath);
        mojo.execute();

        String fileToTransform = "doc1.xml";
        Document doc1 = parse(new File(xmlInputDirectory, fileToTransform));
        doc1.normalize();
        Document doc2 = parse(new File(xmlOutputDirectory, fileToTransform));
        doc2.normalize();
        Element doc1Element = doc1.getDocumentElement();
        assertEquals("doc1", doc1Element.getLocalName());
        assertNull(doc1Element.getNamespaceURI());
        Element doc2Element = doc2.getDocumentElement();
        assertEquals("doc2", doc2Element.getLocalName());
        assertNull(doc2Element.getNamespaceURI());
        Node text1 = doc1Element.getFirstChild();
        assertNotNull(text1);
        assertNull(text1.getNextSibling());
        assertEquals(Node.TEXT_NODE, text1.getNodeType());
        Node text2 = doc2Element.getFirstChild();
        assertNotNull(text2);
        assertNull(text2.getNextSibling());
        assertEquals(Node.TEXT_NODE, text2.getNodeType());
        assertEquals(text1.getNodeValue(), text2.getNodeValue());
    }

    /**
     * MOJO-1438: a catalog that maps the DTD's public id, on an input with a {@code DOCTYPE}. The stylesheet does not
     * read the input, so this checks only that the transformation runs and writes its output.
     */
    @Test
    void transformWithCatalog() throws Exception {
        String dir = "src/test/mojo-1438-transform";
        newMojo(dir).execute();

        Document doc = parse(new File(fixture(dir), "target/generated-resources/xml/xslt/doc1.xml"));
        assertEquals("root", doc.getDocumentElement().getLocalName());
    }

    /**
     * Builds the xinclude test project, tests xinclude enabled transformation
     * @throws Exception The test failed.
     */
    @Test
    void itXIncludeEnabled() throws Exception {
        String projectPath = "src/test/xinclude-xsl";
        File projectDirectory = fixture(projectPath);
        File targetDirectory = new File(projectDirectory, "target");
        if (targetDirectory.exists()) {
            FileUtils.cleanDirectory(targetDirectory);
        }
        File xmlInputDirectory = new File(projectDirectory, "xml");
        File xmlOutputDirectory = new File(targetDirectory, "generated-resources/xml/xslt");
        /* copy to target since that is in an SCM-ignored directory */
        FileUtils.copyDirectory(xmlInputDirectory, xmlOutputDirectory, "*.xml", null);

        TransformMojo mojo = (TransformMojo) newMojo(projectPath);
        mojo.execute();

        Document doc = parse(new File(xmlOutputDirectory, "book.xml"));

        XPath xPath = XPathFactory.newInstance().newXPath();

        // Make simple assertions
        List<String> xPathNodes = Arrays.asList("//book", "//book/chapter", "//book/chapter/section");

        for (String xpath : xPathNodes) {
            assertNotNull(xPath.evaluate(xpath, doc, XPathConstants.NODE), "Missing :" + xpath);
        }
        assertEquals("Hello World", xPath.evaluate("normalize-space(//book/chapter/section)", doc));
    }

    /**
     * Builds the xinclude test project, tests xinclude disabled transformation
     * @throws Exception The test failed.
     */
    @Test
    void itXIncludeDisabled() throws Exception {
        String projectPath = "src/test/xinclude-xsl";
        File projectDirectory = fixture(projectPath);
        File targetDirectory = new File(projectDirectory, "target");
        if (targetDirectory.exists()) {
            FileUtils.cleanDirectory(targetDirectory);
        }
        File xmlInputDirectory = new File(projectDirectory, "xml");
        File xmlOutputDirectory = new File(targetDirectory, "generated-resources/xml/xslt");
        /* copy to target since that is in an SCM-ignored directory */
        FileUtils.copyDirectory(xmlInputDirectory, xmlOutputDirectory, "*.xml", null);

        TransformMojo mojo = (TransformMojo) newMojo(projectPath);
        mojo.execute();

        Document doc = parse(new File(xmlOutputDirectory, "chapter.xml"));

        XPath xPath = XPathFactory.newInstance().newXPath();

        // Make simple assertions
        List<String> xPathNodes = Arrays.asList(
                "//chapter",
                "//chapter/*[local-name()='include']",
                "//chapter/*[local-name()='include']/*[local-name()='fallback']/fallbackSection");

        for (String xpath : xPathNodes) {
            assertNotNull(xPath.evaluate(xpath, doc, XPathConstants.NODE), "Missing :" + xpath);
        }
    }
}
