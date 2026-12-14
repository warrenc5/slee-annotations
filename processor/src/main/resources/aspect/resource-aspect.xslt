<?xml version="1.0" encoding="UTF-8"?>
<!--
  resource aspect templates.
  Split out of aspect/aspect.xslt by tools/split-aspect.py; included
  (once) by the master stylesheet aspect/aspect.xslt.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:template name="resource-ann-resourceadaptor" match="element[@kind='CLASS']/annotation[@name=$ANN_RESOURCEADAPTOR]" priority="1">

        /*
        RA
        */
        <xsl:value-of select="$TYPE_RESOURCEADAPTORCONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__context;
        </xsl:text>
        <xsl:value-of select="$TYPE_INITIALCONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__iContext;</xsl:text>
        <xsl:value-of select="$TYPE_CONFIGPROPERTIES" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__configProperties;</xsl:text>
        <xsl:value-of select="$TYPE_ALARMFACILITY" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__alarmFacility;</xsl:text>

        <xsl:apply-templates select="." mode="method-intercept-pointcut">
            <xsl:with-param name="method-name" select="'setResourceAdaptorContext'" />
            <xsl:with-param name="arg-type" select="$TYPE_RESOURCEADAPTORCONTEXT" />
        </xsl:apply-templates>

        <xsl:apply-templates select="." mode="method-intercept-pointcut">
            <xsl:with-param name="arg-type" select="$TYPE_CONFIGPROPERTIES" />
            <xsl:with-param name="method-name" select="'raConfigure'" />
        </xsl:apply-templates>

        <xsl:variable name="enclosing" select="../@enclosing" />

    </xsl:template>

    <!--ENV ENTRIES-->


    <xsl:template name="resource-ann-resource-type-exampleresourceadaptorsbbinterface" match="element/annotation[@name=$ANN_RESOURCE and @type=$TYPE_EXAMPLERESOURCEADAPTORSBBINTERFACE]" priority="1">
        <xsl:apply-templates select="." mode="get-field-jndi-pointcut">
            <xsl:with-param name="jndi-name" select="concat('&quot;',element[@name='name']/@value,'&quot;')" />
        </xsl:apply-templates>
    </xsl:template>


    <!--RA BINDING -->
    <xsl:template name="resource-ann-resource-type-exampleactivitycontextinterfacefactory" match="element/annotation[@name=$ANN_RESOURCE and @type=$TYPE_EXAMPLEACTIVITYCONTEXTINTERFACEFACTORY]" priority="1">
        <xsl:apply-templates select="." mode="get-field-jndi-pointcut">
            <xsl:with-param name="jndi-name" select="concat('&quot;',element[@name='name']/@value,'&quot;')" />
        </xsl:apply-templates>
    </xsl:template>

    <xsl:template name="resource-ann-resource-type-resourceadaptorcontext" match="element/annotation[@name=$ANN_RESOURCE and @type=$TYPE_RESOURCEADAPTORCONTEXT]" priority="1">
        //set ra context
        <xsl:apply-templates select="." mode="get-field-pointcut" />
    </xsl:template>

    <xsl:template name="resource-type-configproperties-ann-resource" match="element[@kind='FIELD' and @type=$TYPE_CONFIGPROPERTIES]/annotation[@name=$ANN_RESOURCE]" priority="1">
        <xsl:apply-templates select="." mode="get-field-pointcut" />
    </xsl:template>

    <xsl:template name="resource-ann-configproperty" match="//element[@kind='FIELD']/annotation[@name=$ANN_CONFIGPROPERTY]" priority="1">
        <xsl:apply-templates select="." mode="get-field-pointcut" />
    </xsl:template>

</xsl:stylesheet>
