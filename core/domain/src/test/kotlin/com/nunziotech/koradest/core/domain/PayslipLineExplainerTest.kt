package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.PayslipLineExplainer
import com.nunziotech.koradest.core.domain.calc.PayslipLineTopic
import org.junit.Assert.assertEquals
import org.junit.Test

class PayslipLineExplainerTest {

    @Test
    fun classifiesCommonNoipaLineDescriptions() {
        assertEquals(PayslipLineTopic.BASE_PAY, PayslipLineExplainer.classify("STIPENDIO TABELLARE"))
        assertEquals(PayslipLineTopic.CIA, PayslipLineExplainer.classify("COMPENSO INDIVIDUALE ACCESSORIO (C.I.A.)"))
        assertEquals(PayslipLineTopic.RPD, PayslipLineExplainer.classify("RETRIBUZIONE PROFESSIONALE DOCENTI"))
        assertEquals(PayslipLineTopic.IRPEF, PayslipLineExplainer.classify("RITENUTA IRPEF ALIQUOTA MEDIA"))
        assertEquals(PayslipLineTopic.REGIONAL_SURTAX, PayslipLineExplainer.classify("ADDIZIONALE REGIONALE IRPEF"))
        assertEquals(PayslipLineTopic.MUNICIPAL_SURTAX, PayslipLineExplainer.classify("ADDIZIONALE COMUNALE ACCONTO"))
        assertEquals(PayslipLineTopic.ESPERO_FUND, PayslipLineExplainer.classify("FONDO ESPERO QUOTA LAVORATORE"))
        assertEquals(PayslipLineTopic.CREDIT_FUND, PayslipLineExplainer.classify("FONDO CREDITO 0,35%"))
        assertEquals(PayslipLineTopic.UNION_FEE, PayslipLineExplainer.classify("QUOTA SINDACALE FLC CGIL"))
        assertEquals(PayslipLineTopic.GENERIC, PayslipLineExplainer.classify("VOCE GENERICA XYZ"))
        assertEquals(PayslipLineTopic.GENERIC, PayslipLineExplainer.classify("RITENUTA 10,35"))
        assertEquals(PayslipLineTopic.GENERIC, PayslipLineExplainer.classify("QUOTA GUILLAUME"))
    }
}
