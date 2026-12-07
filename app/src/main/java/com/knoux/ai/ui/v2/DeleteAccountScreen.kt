package com.knoux.ai.ui.v2

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.knoux.ai.auth.KnouxAuthController
import kotlinx.coroutines.launch

/**
 * Account data erasure.
 *
 * Calls the Supabase SECURITY INVOKER RPC `ka_erase_my_account` under the user's
 * own JWT, so RLS scopes it to that user's rows, then shows the real per-table
 * audit receipt the function returns and signs out locally.
 *
 * It states plainly that deleting the auth account itself is a server-side step:
 * the client cannot delete auth.users and must never hold the service_role key.
 * No screen claims the account itself was removed.
 */
@Composable
fun V2DeleteAccountScreen(
    controller: KnouxAuthController,
    onBack: () -> Unit,
    onPro: () -> Unit,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(EraseStage.Intro) }
    var busy by remember { mutableStateOf(false) }
    var receipt by remember { mutableStateOf<Map<String, Long>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun runErase() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val result = controller.eraseMyAccount()
                runCatching { controller.signOut() }
                receipt = result
                stage = EraseStage.Done
            } catch (_: Exception) {
                error = "تعذّر إتمام حذف بيانات الحساب. تحقق من الاتصال وحاول مرة أخرى."
            } finally {
                busy = false
            }
        }
    }

    InteriorScaffold(onBack = onBack, onPro = onPro) {
        item { PageHeading("حذف حسابي", "إزالة بياناتك المخزّنة على الخدمة", Icons.Rounded.DeleteForever, V2Pink) }
        when (stage) {
            EraseStage.Intro -> {
                item {
                    V2GlassCard(Modifier.fillMaxWidth(), padding = 14.dp, radius = 18.dp, glow = V2Pink, borderAlpha = .34f) {
                        Column {
                            KText("ما الذي يُحذف؟", size = 11.sp, weight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            KText(
                                "تُحذف صفوف بياناتك على الخدمة: ملف الحساب، الأجهزة، جلسات الفحص، طلبات العمليات ونتائجها، لقطات التخزين وعينات البطارية. هذا الإجراء لا رجعة فيه.",
                                size = 9.5.sp,
                                color = V2Soft,
                            )
                            Spacer(Modifier.height(8.dp))
                            KText(
                                "ملاحظة صريحة: التطبيق لا يستطيع حذف حساب الدخول نفسه (auth) من الجهاز؛ هذه الخطوة تُنفَّذ من جهة الخادم بمفتاح الخدمة. بعد إتمام هذا الإجراء ستُسجَّل خروجك على هذا الجهاز.",
                                size = 9.sp,
                                color = V2Muted,
                            )
                        }
                    }
                }
                item { V2GradientButton("متابعة إلى التأكيد", { stage = EraseStage.Confirm }, icon = Icons.Rounded.Warning, height = 48.dp) }
            }

            EraseStage.Confirm -> {
                item {
                    V2GlassCard(Modifier.fillMaxWidth(), padding = 14.dp, radius = 18.dp, glow = V2Amber, borderAlpha = .45f) {
                        Column {
                            KText("تأكيد نهائي", size = 11.sp, weight = FontWeight.Bold, color = V2Amber)
                            Spacer(Modifier.height(6.dp))
                            KText("هل أنت متأكد؟ لا يمكن التراجع عن حذف بيانات الحساب.", size = 9.5.sp, color = V2Amber)
                        }
                    }
                }
                error?.let { message ->
                    item { KText(message, size = 9.5.sp, color = V2Pink) }
                }
                item {
                    V2GradientButton(
                        if (busy) "جارٍ الحذف…" else "نعم، احذف بيانات حسابي",
                        { runErase() },
                        icon = Icons.Rounded.DeleteForever,
                        height = 48.dp,
                    )
                }
            }

            EraseStage.Done -> {
                item {
                    V2GlassCard(Modifier.fillMaxWidth(), padding = 14.dp, radius = 18.dp, glow = V2Green, borderAlpha = .40f) {
                        Column {
                            KText("تم حذف بيانات الحساب", size = 11.sp, weight = FontWeight.Bold, color = V2Green)
                            Spacer(Modifier.height(6.dp))
                            val r = receipt.orEmpty()
                            KText("الأجهزة: ${r["erased_devices"] ?: 0} · الجلسات: ${r["erased_scan_sessions"] ?: 0}", size = 9.sp, color = V2Soft)
                            KText("طلبات العمليات: ${r["erased_operation_requests"] ?: 0} · النتائج: ${r["erased_item_outcomes"] ?: 0}", size = 9.sp, color = V2Soft)
                            KText("لقطات التخزين: ${r["erased_storage_snapshots"] ?: 0} · البطارية: ${r["erased_battery_samples"] ?: 0}", size = 9.sp, color = V2Soft)
                            Spacer(Modifier.height(8.dp))
                            KText(
                                "سُجّلت خروجك على هذا الجهاز. لحذف حساب الدخول نفسه، تواصل معنا عبر البريد المذكور في سياسة الخصوصية.",
                                size = 9.sp,
                                color = V2Muted,
                            )
                        }
                    }
                }
                item { V2GradientButton("العودة للرئيسية", onDone, icon = Icons.Rounded.CheckCircle, height = 48.dp) }
            }
        }
    }
}

private enum class EraseStage { Intro, Confirm, Done }
