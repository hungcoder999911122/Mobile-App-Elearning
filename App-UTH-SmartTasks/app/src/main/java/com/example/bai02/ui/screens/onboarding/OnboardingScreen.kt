package com.example.bai02.ui.screens.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.example.bai02.R
import kotlinx.coroutines.launch

val onboardingPages = listOf(
    OnboardingPage(
        id = 1,
        title = "Mọi việc, gọn trong một chỗ",
        description = "Ghi lại bài tập, việc nhà, lịch hẹn. Không còn quên việc nào.",
        image = R.drawable.ic_container,
        buttonText = "Tiếp tục"
    ),
    OnboardingPage(
        id = 2,
        title = "Chia theo Học tập và Cuộc sống",
        description = "Mỗi việc có nhóm riêng, nhìn là biết hôm nay cần làm gì.",
        image = R.drawable.ic_container_1,
        buttonText = "Tiếp tục"
    ),
    OnboardingPage(
        id = 3,
        title = "Nhắc đúng lúc",
        description = "Bật thông báo để UTH Todo nhắc bạn trước hạn chót.",
        image = R.drawable.ic_container_2,
        buttonText = "Bắt đầu ngay"
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainOnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val coroutineScope = rememberCoroutineScope()

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { position ->
        val currentPageData = onboardingPages[position]

        OnboardingContent(
            page = currentPageData,
            onSkipClicked = {
                // Nhấn "Bỏ qua" -> Hoàn tất Onboarding và chuyển thẳng đến Đăng nhập
                onFinished()
            },
            onNextClicked = {
                if (pagerState.currentPage < onboardingPages.size - 1) {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = pagerState.currentPage + 1,
                            animationSpec = tween(
                                durationMillis = 400,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                } else {
                    // Trang cuối cùng (Bắt đầu ngay) -> Hoàn tất Onboarding
                    onFinished()
                }
            }
        )
    }
}

