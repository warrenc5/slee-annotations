<?xml version="1.0" encoding="UTF-8"?>
<!--
  event aspect templates.
  Split out of aspect/aspect.xslt by tools/split-aspect.py; included
  (once) by the master stylesheet aspect/aspect.xslt.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:template name="event-ann-eventhandler" match="element[@kind='METHOD']/annotation[@name=$ANN_EVENTHANDLER and @abstract='true']" priority="1">
        //event handler call super
        <xsl:value-of select="@modifiers" />
        <xsl:text> </xsl:text>
        <xsl:value-of select="../@type" />
        <xsl:text> </xsl:text>
        <xsl:value-of select="../@enclosing" />.<xsl:value-of select="../@name" />
        <xsl:text>(</xsl:text>
        <xsl:value-of select="../@params" />
        <xsl:text>)</xsl:text>
        <xsl:choose>
            <xsl:when test="../@super-call">
                <xsl:text>{</xsl:text>
                <xsl:value-of select="../@super-call" />
                <xsl:text>}</xsl:text>
            </xsl:when>
            <xsl:otherwise>
                <xsl:text> {}</xsl:text>
            </xsl:otherwise>
        </xsl:choose>
    </xsl:template>

</xsl:stylesheet>
