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
import androidx.compose.ui.res.stringResource
import com.example.bai02.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainOnboardingScreen(
    onFinished: () -> Unit
) {
    val onboardingPages = listOf(
        OnboardingPage(
            id = 1,
            title = stringResource(R.string.onboarding_page1_title),
            description = stringResource(R.string.onboarding_page1_desc),
            image = R.drawable.ic_container,
            buttonText = stringResource(R.string.onboarding_next)
        ),
        OnboardingPage(
            id = 2,
            title = stringResource(R.string.onboarding_page2_title),
            description = stringResource(R.string.onboarding_page2_desc),
            image = R.drawable.ic_container_1,
            buttonText = stringResource(R.string.onboarding_next)
        ),
        OnboardingPage(
            id = 3,
            title = stringResource(R.string.onboarding_page3_title),
            description = stringResource(R.string.onboarding_page3_desc),
            image = R.drawable.ic_container_2,
            buttonText = stringResource(R.string.onboarding_start_now)
        )
    )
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

