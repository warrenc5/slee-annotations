<?xml version="1.0" encoding="UTF-8"?>
<!--
  sbb aspect templates.
  Split out of aspect/aspect.xslt by tools/split-aspect.py; included
  (once) by the master stylesheet aspect/aspect.xslt.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:template name="sbb-ann-sbb" match="element[@kind='CLASS']/annotation[@name=$ANN_SBB]" priority="1">
        /*
        Sbb
        */
        <xsl:value-of select="$TYPE_SBBCONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__context;
        </xsl:text>
        <xsl:value-of select="$TYPE_INITIALCONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__iContext;
        </xsl:text>
        <xsl:value-of select="$TYPE_ALARMFACILITY" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__alarmFacility;
        </xsl:text>

        <xsl:apply-templates select="." mode="method-intercept-pointcut">
            <xsl:with-param name="arg-type" select="$TYPE_SBBCONTEXT" />
            <xsl:with-param name="method-name" select="'setSbbContext'" />
        </xsl:apply-templates>

        <xsl:variable name="enclosing" select="../@enclosing" />
        <xsl:apply-templates select="//methods[@enclosing = $enclosing]" mode="out" />
        <xsl:apply-templates select="//element[@kind='METHOD' and @enclosing = $enclosing]" mode="out" />

    </xsl:template>

    <xsl:template name="sbb-ann-childrelation" match="element[@kind='FIELD']/annotation[@name=$ANN_CHILDRELATION]">
        <xsl:text>public abstract </xsl:text><xsl:value-of select="$TYPE_CHILDRELATION" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@enclosing" />
        <xsl:text>.get</xsl:text>
        <xsl:value-of select="@processed-value" />
        <xsl:text>ChildRelation();
        </xsl:text>
        <xsl:value-of select="$TYPE_CHILDRELATION" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@enclosing" />
        <xsl:text>.tmp</xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>= null;
        </xsl:text>
        <xsl:apply-templates select="." mode="get-field-pointcut" />
    </xsl:template>

    <xsl:template name="sbb-ann-cmpfield" match="element[@kind='FIELD']/annotation[@name=$ANN_CMPFIELD]">

        //TODO add debug advice around added abstracts
        <xsl:text>
            public abstract </xsl:text>
        <xsl:value-of select="../@type" />
        <xsl:text> </xsl:text>
        <xsl:value-of select="../@enclosing" />
        <xsl:text>.get</xsl:text>
        <xsl:value-of select="@processed-value" />
        <xsl:text>() ;
        </xsl:text>
        <xsl:text>
            public abstract void </xsl:text>
        <xsl:value-of select="../@enclosing" />
        <xsl:text>.set</xsl:text>
        <xsl:value-of select="@processed-value" />
        <xsl:text>(</xsl:text>
        <xsl:value-of select="../@type" />
        <xsl:text> arg1);
        </xsl:text>

        <xsl:apply-templates select="." mode="get-field-pointcut" />
        <xsl:apply-templates select="." mode="set-field-pointcut" />
    </xsl:template>

    <!-- INITIATORS -->
    <xsl:template name="sbb-ann-resource-type-sbbcontext" match="element[@kind='FIELD']/annotation[@name=$ANN_RESOURCE and @type=$TYPE_SBBCONTEXT]" priority="1">
        //set sbb context
        <xsl:apply-templates select="." mode="get-field-pointcut" />
    </xsl:template>

    <!--TODO  isAbstract -->
    <xsl:template name="sbb-ann-resource-type-sbbcontext-2" match="element[@kind='METHOD']/annotation[@name=$ANN_RESOURCE and @type=$TYPE_SBBCONTEXT]" priority="1">
        //set sbb context

        <xsl:text>
            public </xsl:text>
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
                <xsl:text>{return null;}</xsl:text>
            </xsl:otherwise>
        </xsl:choose>
        <xsl:text>
        </xsl:text>

        <xsl:apply-templates select="." mode="method-intercept-pointcut-0">
            <xsl:with-param name="method-name" select="../@name" />
            <xsl:with-param name="return-type" select="../@type" />
        </xsl:apply-templates>
    </xsl:template>

    <xsl:template name="sbb-ann-resource-type-examplesbblocalobject" match="element/annotation[@name=$ANN_RESOURCE and @type=$TYPE_EXAMPLESBBLOCALOBJECT]" priority="1">
        //sbb local object
    </xsl:template>

    <!--CALCULATED -->
    <xsl:template name="sbb-ann-resource-type-examplesbblocalobject-2" match="element/annotation[@name=$ANN_RESOURCE and @type=$TYPE_EXAMPLESBBLOCALOBJECT]" priority="1">
        //profile local object
    </xsl:template>

</xsl:stylesheet>
