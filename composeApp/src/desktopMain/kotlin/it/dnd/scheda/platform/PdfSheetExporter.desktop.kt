package it.dnd.scheda.platform

import it.dnd.scheda.data.pdf.PdfSheetFieldMapper
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField
import java.io.ByteArrayOutputStream

object PdfSheetExporter {
    fun generateCharacterPdf(
        sheet: CharacterSheet,
        strings: AppStrings = StringsEn,
        characterCatalog: MergedCharacterCatalog = MergedCharacterCatalog(),
        distanceUnit: DistanceUnit = DistanceUnit.FEET
    ): ByteArray {
        val stream = PdfSheetExporter::class.java.getResourceAsStream("/5E_CharacterSheet_Fillable.pdf")
            ?: error(strings.pdfTemplateNotFoundError)

        val formValues = PdfSheetFieldMapper.map(sheet, strings, characterCatalog, distanceUnit)

        stream.use { inputStream ->
            PDDocument.load(inputStream).use { document ->
                val acroForm = document.documentCatalog.acroForm

                formValues.textFields.forEach { (fieldName, value) ->
                    val field = acroForm.getField(fieldName) as? PDTextField ?: return@forEach
                    if (runCatching { field.value = value }.isFailure) {
                        field.value = PdfSheetFieldMapper.sanitizeForPdfAscii(value)
                    }
                }
                formValues.checkBoxes.forEach { (fieldName, checked) ->
                    (acroForm.getField(fieldName) as? PDCheckBox)?.apply {
                        if (checked) check() else unCheck()
                    }
                }

                if (runCatching { acroForm.refreshAppearances() }.isFailure) {
                    formValues.textFields.forEach { (fieldName, value) ->
                        val field = acroForm.getField(fieldName) as? PDTextField ?: return@forEach
                        field.value = PdfSheetFieldMapper.sanitizeForPdfAscii(value)
                    }
                    acroForm.refreshAppearances()
                }

                val out = ByteArrayOutputStream()
                document.save(out)
                return out.toByteArray()
            }
        }
    }
}
