import json
import re

import functions_framework
from firebase_admin import initialize_app
from flask import Request, Response

from accounts import (
    check_gstin,
    complete_google_profile,
    delete_account,
    profile_update,
    register,
    shop_trust,
    username_available,
)
from admin_web import app_update_page as admin_app_update_page
from admin_web import app_update_save as admin_app_update_save
from admin_web import dashboard_page as admin_dashboard_page
from admin_web import login_auth as admin_login_auth
from admin_web import login_page as admin_login_page
from admin_web import logout as admin_logout
from admin_web import vendor_activate as admin_vendor_activate
from admin_web import vendor_deactivate as admin_vendor_deactivate
from admin_web import vendor_delete as admin_vendor_delete
from admin_web import inquiry_delete_page as admin_inquiry_delete
from admin_web import inquiry_detail_page as admin_inquiry_detail
from admin_web import chat_list_page as admin_chat_list
from admin_web import chat_thread_page as admin_chat_thread
from admin_web import inquiry_list_page as admin_inquiry_list
from admin_web import invoice_list_page as admin_invoice_list
from admin_web import invoice_page as admin_invoice_page
from admin_web import vendor_add_page as admin_vendor_add
from admin_web import vendor_edit_page as admin_vendor_edit
from admin_web import vendor_list_page as admin_vendor_list
from admin_web import vendor_store_page as admin_vendor_store
from admin_web import vendor_update_page as admin_vendor_update
from admin_api import (
    activate,
    admin_delete_product,
    admin_set_stock_date,
    save_announcement,
    warn_vendor,
    admin_products,
    current_admin,
    create_inquiry,
    dashboard,
    deactivate,
    delete_vendor,
    inquiries,
    inquiry_delete,
    inquiry_show,
    invoice_html,
    invoice_show,
    invoices,
    login as admin_login,
    requirement_close,
    requirement_show,
    requirements,
    vendor_show,
    vendor_store,
    vendor_update,
    vendors,
)
from auth import acknowledge_warning, consume_app_handoff, issue_app_handoff, login, login_with_firebase, vendor_status
from catalog import announcement_text, home_showcase, list_products, product_categories, public_product_list
from shorts import create_short, delete_independent_short, list_shorts
from moderation import (
    admin_requirements_list,
    admin_shorts,
    admin_update_product,
    hide_product,
    hide_requirement,
    hide_short,
    permanent_delete_product,
    permanent_delete_requirement,
    permanent_delete_short,
    product_detail,
    restore_product,
    restore_requirement,
    restore_short,
    soft_delete_requirement,
    soft_delete_short,
)
from official_messages import (
    cancel_campaign,
    compose as official_compose,
    inbox as official_inbox,
    list_campaigns,
    preview_recipients,
    reply as official_reply,
    reports as official_reports,
    save_template,
    search_dealers,
    templates as official_templates,
    thread as official_thread,
)
from official_account import ensure_official_account
from admin_content_web import (
    product_delete as admin_product_delete_page,
    product_edit_page,
    product_edit_save,
    product_hide as admin_product_hide_page,
    product_permanent_delete as admin_product_permanent_page,
    product_restore as admin_product_restore_page,
    product_view_page,
    products_page,
    requirement_action,
    requirements_page,
    short_action,
    shorts_page,
)
from admin_official_web import (
    official_cancel,
    official_home,
    official_send,
    official_template_save,
    official_test_accounts,
    official_thread_page,
    official_thread_reply,
)
from market import list_market, market_listing
from messages import admin_thread, admin_threads, chat, contacts, conversations, send_message
from retail import categories as retail_categories
from retail import inquiry as retail_inquiry
from retail import product as retail_product
from retail import products as retail_products
from requirements_api import close as close_requirement
from requirements_api import create as create_requirement
from requirements_api import delete as delete_requirement
from requirements_api import feed as requirement_feed
from requirements_api import mine as my_requirements
from app_update import admin_get as app_update_admin_get
from app_update import admin_notify as app_update_admin_notify
from app_update import admin_save as app_update_admin_save
from app_update import public_config as app_update_public
from push_apns import gst_alert, push_test
from push_tokens import delete_admin as delete_admin_push
from push_tokens import delete_vendor as delete_vendor_push
from push_tokens import save_admin as save_admin_push
from push_tokens import save_vendor as save_vendor_push
from subscription import app_success, checkout, create_order, verify as verify_payment
from web_session import acknowledge as vendor_acknowledge
from web_session import auth_status, dashboard as vendor_dashboard
from web_session import forgot_page as vendor_forgot_page
from web_session import forgot_send as vendor_forgot_send
from web_session import attach_vendor_cookie
from web_session import google_auth_page as vendor_google_auth_page
from web_session import login_auth as vendor_login_auth
from web_session import login_page as vendor_login_page
from web_session import logout as vendor_logout
from web_session import register_page as vendor_register_page
from web_session import phone_auth_page as vendor_phone_auth_page
from web_session import register_send_otp as vendor_register_send_otp
from web_session import register_verify_otp as vendor_register_verify_otp
from web_session import register_send_mobile_otp as vendor_register_send_mobile_otp
from web_session import register_verify_mobile_otp as vendor_register_verify_mobile_otp
from web_session import reset_store as vendor_reset_store
from web_session import register_store as vendor_register_store
from web_session import complete_profile_page as vendor_complete_profile_page
from web_session import complete_profile_store as vendor_complete_profile_store
from vendor_invoices import invoice_list as vendor_invoice_list
from vendor_invoices import invoice_page as vendor_invoice_page
from vendor_messages import inbox as vendor_messages
from vendor_messages import poll as vendor_message_poll
from vendor_requirements import board as vendor_requirements
from vendor_search import lot_page as vendor_lot_page
from vendor_search import search_page as vendor_search_page
from vendor_requirements import close_post as vendor_requirement_close
from vendor_requirements import create_page as vendor_requirement_create
from vendor_requirements import remove_post as vendor_requirement_delete
from vendor_requirements import store as vendor_requirement_store
from vendor_messages import send as vendor_message_send
from vendor_profile import profile_page as vendor_profile_page
from vendor_profile import profile_store as vendor_profile_store
from vendor_profile import verification_page as vendor_verification_page
from vendor_profile import verification_store as vendor_verification_store
from vendor_products import activate as vendor_product_activate
from vendor_products import add_form as vendor_product_add
from vendor_products import deactivate as vendor_product_deactivate
from vendor_products import delete_image as vendor_product_delete_image
from vendor_products import edit_form as vendor_product_edit
from vendor_products import product_list as vendor_product_list
from vendor_products import remove as vendor_product_remove
from vendor_products import stock_sheet_page as vendor_stock_sheet
from vendor_products import save as vendor_product_save
from vendor_products import store as vendor_product_store
from web_session import vendor_session
from password_reset import forgot_password, reset_password
from email_verify import confirm_email_otp, send_email_otp
from phone_verify import confirm_mobile_otp
from products_write import (
    add_product,
    delete_product,
    delete_short,
    delete_stock_sheet,
    read_product_image,
    read_stock_sheet,
    read_stored_image,
    update_product,
    upload_product_image,
    upload_short,
    upload_stock_sheet,
)
from media_upload import start_video_upload

initialize_app()


SITE_ORIGINS = {
    "https://mylaptopmarket.com",
    "https://www.mylaptopmarket.com",
    "https://auth.mylaptopmarket.com",
    "https://mylaptopmarket-app.firebaseapp.com",
    "https://mylaptopmarket-app.web.app",
}


def _cors(response: Response, req: Request) -> Response:
    origin = (req.headers.get("Origin") or "").rstrip("/")
    if origin in SITE_ORIGINS:
        response.headers["Access-Control-Allow-Origin"] = origin
        response.headers["Access-Control-Allow-Credentials"] = "true"
        response.headers["Vary"] = "Origin"
    else:
        response.headers["Access-Control-Allow-Origin"] = "*"
    return response


def _firebase_sign_in_result(result: dict, handoff: str) -> Response:
    vendor = result.get("vendor") or {}
    vendor_id = int(vendor.get("id") or result.get("vendor_id") or 0)
    signup_token = str(result.get("signup_token") or "")
    if handoff == "app" and (vendor_id > 0 or signup_token):
        code = issue_app_handoff(vendor_id, signup_token)
        return _json({"redirect": "mylaptopmarket://auth?code=" + code})
    if result.get("success"):
        redirect = result.get("redirect") or "dashboard"
        if result.get("code") == "needs_profile":
            redirect = "complete-profile"
        response = _json(
            {
                "success": True,
                "code": result.get("code") or "",
                "redirect": redirect,
                "message": result.get("message") or "",
                "vendor": vendor,
            }
        )
        # Cookie needs raw vendor fields; rebuild a minimal row if payload-only.
        cookie_vendor = {
            "id": vendor_id or int(vendor.get("id") or 0),
            "username": vendor.get("username"),
            "shop_name": vendor.get("shop_name") or "",
        }
        return attach_vendor_cookie(response, cookie_vendor)
    return _json(result)


def _firebase_sign_in(req: Request) -> Response:
    body = req.get_json(silent=True) or {}
    handoff = body.get("handoff") if body.get("handoff") == "app" else ""
    return _firebase_sign_in_result(
        login_with_firebase(body.get("id_token"), defer_create=(handoff == "app")),
        handoff,
    )


def _json(body: dict, status: int = 200) -> Response:
    response = Response(json.dumps(body, default=str), status=status, mimetype="application/json")
    try:
        from flask import request as current
        return _cors(response, current)
    except RuntimeError:
        response.headers["Access-Control-Allow-Origin"] = "*"
        return response


def _scheduler_ok(req: Request) -> bool:
    header = req.headers.get("Authorization") or ""
    if not header.lower().startswith("bearer "):
        return False
    token = header[7:].strip()
    if token == "":
        return False
    try:
        from google.auth.transport import requests as google_requests
        from google.oauth2 import id_token

        audiences = []
        raw = (req.url or "").split("?", 1)[0]
        path = req.path or ""
        for candidate in (
            raw,
            ("https://" + raw[7:]) if raw.startswith("http://") else "",
            "https://api-cpdjr5brxa-el.a.run.app" + path,
            "https://asia-south1-mylaptopmarket-app.cloudfunctions.net/api" + path,
        ):
            if candidate and candidate not in audiences:
                audiences.append(candidate)
        info = None
        last_error = None
        for audience in audiences:
            try:
                info = id_token.verify_oauth2_token(token, google_requests.Request(), audience=audience)
                break
            except Exception as error:
                last_error = error
        if info is None:
            raise last_error or ValueError("Scheduler token audience mismatch")
        email = str(info.get("email") or "")
        return email.endswith(".gserviceaccount.com")
    except Exception:
        return False


def _path(req: Request) -> str:
    path = (req.path or "/").split("?", 1)[0]
    if path.startswith("/mylaptop/"):
        path = path[len("/mylaptop") :]
    host = (req.host or "").split(":")[0].lower()
    if host in {"mylaptopmarket.com", "www.mylaptopmarket.com"} and path.startswith("/api/"):
        path = path[len("/api") :]
    elif path.startswith("/api/admin"):
        accept = (req.headers.get("Accept") or "").lower()
        auth = req.headers.get("Authorization") or req.headers.get("X-Admin-Token") or req.args.get("token")
        if "text/html" in accept and not auth:
            path = path[len("/api") :]
    if not path.startswith("/"):
        path = "/" + path
    return path.rstrip("/") or "/"


@functions_framework.http
def api(req: Request) -> Response:
    if req.method == "OPTIONS":
        response = Response("", status=204)
        response.headers["Access-Control-Allow-Methods"] = "GET,HEAD,POST,OPTIONS"
        response.headers["Access-Control-Allow-Headers"] = "Content-Type, Authorization, X-Admin-Token, Range"
        return _cors(response, req)

    path = _path(req)
    if req.method == "GET" and path == "/subscription/checkout":
        return checkout(req)
    if req.method == "POST" and path == "/subscription/create_order":
        payload, status = create_order(req)
        return _json(payload, status)
    if req.method == "POST" and path == "/subscription/verify":
        return verify_payment(req)
    if req.method == "GET" and path == "/subscription/app-success":
        return app_success(req)

    if req.method == "GET" and path == "/admin/login":
        return admin_login_page()
    if req.method == "POST" and path == "/admin/loginAuth":
        return admin_login_auth(req)
    if req.method == "GET" and path == "/admin/dashboard":
        return admin_dashboard_page(req)
    if req.method == "GET" and path == "/admin/analytics":
        from admin_crm_web import analytics_page

        return analytics_page(req)
    if req.method == "GET" and path == "/admin/search":
        from admin_crm_web import search_json

        return search_json(req)
    if req.method in {"GET", "POST"} and path == "/admin/gst":
        from admin_crm_web import gst_page

        return gst_page(req)
    if req.method == "GET" and path == "/admin/activity":
        from admin_crm_web import activity_page

        return activity_page(req)
    if req.method == "GET" and path == "/admin/warnings":
        from admin_crm_web import warnings_page

        return warnings_page(req)
    if path == "/admin/warnings/new":
        from admin_crm_web import warning_form_page, warning_send_page

        if req.method == "POST":
            return warning_send_page(req)
        return warning_form_page(req)
    if req.method == "GET" and path == "/admin/audit":
        from admin_crm_web import audit_page

        return audit_page(req)
    if path == "/admin/settings":
        from admin_crm_web import settings_page

        return settings_page(req)
    if path == "/admin/access":
        from admin_crm_web import access_page

        return access_page(req)
    if req.method == "GET" and path == "/admin/push":
        from admin_crm_web import push_page

        return push_page(req)
    if req.method == "GET" and path == "/admin/campaigns/new":
        from admin_campaign_web import composer_page

        return composer_page(req)
    if req.method == "POST" and path == "/admin/campaigns/save":
        from admin_campaign_web import save_page

        return save_page(req)
    if req.method == "GET" and path == "/admin/campaigns":
        from admin_campaign_web import list_page

        return list_page(req)
    if req.method == "GET" and path == "/admin/campaigns/drafts":
        from admin_campaign_web import list_page

        return list_page(req, "draft", "campaigns/drafts")
    if req.method == "GET" and path == "/admin/campaigns/scheduled":
        from admin_campaign_web import list_page

        return list_page(req, "scheduled", "campaigns/scheduled")
    if req.method == "GET" and path == "/admin/campaigns/sent":
        from admin_campaign_web import list_page

        return list_page(req, "sent", "campaigns/sent")
    if req.method == "GET" and path == "/admin/campaigns/templates":
        from admin_campaign_web import templates_page

        return templates_page(req)
    if req.method == "GET" and path == "/admin/campaigns/analytics":
        from admin_campaign_web import analytics_page as campaign_analytics_page

        return campaign_analytics_page(req)
    if req.method == "GET" and path == "/admin/campaigns/history":
        from admin_campaign_web import history_page

        return history_page(req)
    campaign_cancel_html = re.fullmatch(r"/admin/campaigns/([^/]+)/cancel", path)
    if req.method == "POST" and campaign_cancel_html:
        from admin_campaign_web import cancel_page

        return cancel_page(req, campaign_cancel_html.group(1))
    campaign_dup_html = re.fullmatch(r"/admin/campaigns/([^/]+)/duplicate", path)
    if req.method == "POST" and campaign_dup_html:
        from admin_campaign_web import duplicate_page

        return duplicate_page(req, campaign_dup_html.group(1))
    if req.method == "GET" and path == "/admin/dealers/suggest":
        from admin_web import _need
        from admin_data import dealer_suggest

        guest = _need(req)
        if guest is not None:
            return guest
        from flask import jsonify

        return jsonify(dealer_suggest(req.args.get("q") or "", limit=int(req.args.get("limit") or 600)))
    if req.method == "GET" and path == "/admin/dealers/places":
        from admin_web import _need
        from admin_data import dealer_places

        guest = _need(req)
        if guest is not None:
            return guest
        from flask import jsonify

        return jsonify(dealer_places())
    if req.method == "GET" and path == "/admin/dealers.csv":
        from admin_crm_web import dealer_csv

        return dealer_csv(req)
    admin_dealer_match = re.fullmatch(r"/admin/dealers/(\d+)", path)
    if req.method == "GET" and admin_dealer_match:
        from admin_crm_web import dealer_profile_page

        return dealer_profile_page(req, int(admin_dealer_match.group(1)))
    admin_dealer_edit = re.fullmatch(r"/admin/dealers/(\d+)/edit", path)
    if req.method == "GET" and admin_dealer_edit:
        from admin_dealer_web import dealer_edit_page

        return dealer_edit_page(req, int(admin_dealer_edit.group(1)))
    admin_dealer_update = re.fullmatch(r"/admin/dealers/(\d+)/update", path)
    if req.method == "POST" and admin_dealer_update:
        from admin_dealer_web import dealer_update_page

        return dealer_update_page(req, int(admin_dealer_update.group(1)))
    admin_dealer_password = re.fullmatch(r"/admin/dealers/(\d+)/password", path)
    if req.method == "POST" and admin_dealer_password:
        from admin_dealer_web import dealer_password_page

        return dealer_password_page(req, int(admin_dealer_password.group(1)))
    admin_dealer_reset = re.fullmatch(r"/admin/dealers/(\d+)/password-reset", path)
    if req.method == "POST" and admin_dealer_reset:
        from admin_dealer_web import dealer_password_reset_page

        return dealer_password_reset_page(req, int(admin_dealer_reset.group(1)))
    admin_dealer_gst = re.fullmatch(r"/admin/dealers/(\d+)/gst", path)
    if req.method == "POST" and admin_dealer_gst:
        from admin_dealer_web import dealer_gst_page

        return dealer_gst_page(req, int(admin_dealer_gst.group(1)))
    admin_dealer_account = re.fullmatch(r"/admin/dealers/(\d+)/account", path)
    if req.method == "POST" and admin_dealer_account:
        from admin_dealer_web import dealer_account_page

        return dealer_account_page(req, int(admin_dealer_account.group(1)))
    admin_dealer_notes = re.fullmatch(r"/admin/dealers/(\d+)/notes", path)
    if req.method == "POST" and admin_dealer_notes:
        from admin_crm_web import dealer_note_save

        return dealer_note_save(req, int(admin_dealer_notes.group(1)))
    if req.method == "GET" and path == "/admin/app_update":
        return admin_app_update_page(req)
    if req.method == "POST" and path == "/admin/app_update":
        return admin_app_update_save(req)
    if req.method == "GET" and path == "/admin/logout":
        return admin_logout(req)
    if req.method == "GET" and path == "/admin/vendor_list":
        return admin_vendor_list(req)
    admin_activate = re.fullmatch(r"/admin/vendor_activate/(\d+)", path)
    if req.method == "GET" and admin_activate:
        return admin_vendor_activate(req, int(admin_activate.group(1)))
    admin_deactivate = re.fullmatch(r"/admin/vendor_deactivate/(\d+)", path)
    if req.method == "GET" and admin_deactivate:
        return admin_vendor_deactivate(req, int(admin_deactivate.group(1)))
    admin_vendor_delete_match = re.fullmatch(r"/admin/vendor_delete/(\d+)", path)
    if req.method == "POST" and admin_vendor_delete_match:
        return admin_vendor_delete(req, int(admin_vendor_delete_match.group(1)))
    if req.method == "GET" and path == "/admin/add_vendor":
        return admin_vendor_add(req)
    if req.method == "POST" and path == "/admin/vendor_store":
        return admin_vendor_store(req)
    admin_vendor_edit_match = re.fullmatch(r"/admin/vendor_edit/(\d+)", path)
    if req.method == "GET" and admin_vendor_edit_match:
        return admin_vendor_edit(req, int(admin_vendor_edit_match.group(1)))
    admin_vendor_update_match = re.fullmatch(r"/admin/vendor_update/(\d+)", path)
    if req.method == "POST" and admin_vendor_update_match:
        return admin_vendor_update(req, int(admin_vendor_update_match.group(1)))
    if req.method == "GET" and path == "/admin/invoices":
        return admin_invoice_list(req)
    admin_invoice_match = re.fullmatch(r"/admin/invoice/(\d+)", path)
    if req.method == "GET" and admin_invoice_match:
        return admin_invoice_page(req, int(admin_invoice_match.group(1)))
    if req.method == "GET" and path == "/admin/chats":
        return admin_chat_list(req)
    admin_chat_match = re.fullmatch(r"/admin/chats/(\d+)/(\d+)", path)
    if req.method == "GET" and admin_chat_match:
        return admin_chat_thread(req, int(admin_chat_match.group(1)), int(admin_chat_match.group(2)))
    if req.method == "GET" and path == "/admin/inquiries":
        return admin_inquiry_list(req)
    admin_inquiry_match = re.fullmatch(r"/admin/inquiry/(\d+)", path)
    if req.method == "GET" and admin_inquiry_match:
        return admin_inquiry_detail(req, int(admin_inquiry_match.group(1)))
    admin_inquiry_delete_match = re.fullmatch(r"/admin/inquiry/(\d+)/delete", path)
    if req.method == "POST" and admin_inquiry_delete_match:
        return admin_inquiry_delete(req, int(admin_inquiry_delete_match.group(1)))
    if req.method == "GET" and path == "/admin/products":
        return products_page(req)
    admin_product_view = re.fullmatch(r"/admin/products/(\d+)", path)
    if req.method == "GET" and admin_product_view:
        return product_view_page(req, int(admin_product_view.group(1)))
    admin_product_edit = re.fullmatch(r"/admin/products/(\d+)/edit", path)
    if admin_product_edit:
        product_id = int(admin_product_edit.group(1))
        if req.method == "GET":
            return product_edit_page(req, product_id)
        if req.method == "POST":
            return product_edit_save(req, product_id)
    admin_product_hide = re.fullmatch(r"/admin/products/(\d+)/hide", path)
    if req.method == "POST" and admin_product_hide:
        return admin_product_hide_page(req, int(admin_product_hide.group(1)))
    admin_product_restore = re.fullmatch(r"/admin/products/(\d+)/restore", path)
    if req.method == "POST" and admin_product_restore:
        return admin_product_restore_page(req, int(admin_product_restore.group(1)))
    admin_product_delete_page_match = re.fullmatch(r"/admin/products/(\d+)/delete", path)
    if req.method == "POST" and admin_product_delete_page_match:
        return admin_product_delete_page(req, int(admin_product_delete_page_match.group(1)))
    admin_product_permanent = re.fullmatch(r"/admin/products/(\d+)/permanent-delete", path)
    if req.method == "POST" and admin_product_permanent:
        return admin_product_permanent_page(req, int(admin_product_permanent.group(1)))
    if req.method == "GET" and path == "/admin/requirements_list":
        return requirements_page(req)
    admin_requirement_action = re.fullmatch(r"/admin/requirements/(\d+)/(hide|restore|delete|permanent-delete)", path)
    if req.method == "POST" and admin_requirement_action:
        action = admin_requirement_action.group(2)
        mapped = "permanent" if action == "permanent-delete" else action
        return requirement_action(req, int(admin_requirement_action.group(1)), mapped)
    if req.method == "GET" and path == "/admin/shorts":
        return shorts_page(req)
    admin_short_action = re.fullmatch(r"/admin/shorts/([^/]+)/(hide|restore|delete|permanent-delete)", path)
    if req.method == "POST" and admin_short_action:
        action = admin_short_action.group(2)
        mapped = "permanent" if action == "permanent-delete" else action
        return short_action(req, admin_short_action.group(1), mapped)
    if req.method == "GET" and path in {"/admin/official", "/admin/official/compose", "/admin/official/inbox"}:
        return official_home(req, "compose")
    if req.method == "GET" and path == "/admin/official/new":
        from admin_official_web import new_conversation_page

        return new_conversation_page(req)
    if req.method == "GET" and path == "/admin/official/poll":
        from admin_official_web import official_poll

        return official_poll(req)
    if req.method == "GET" and path == "/admin/official/broadcast":
        return official_home(req, "broadcast")
    official_status_match = re.fullmatch(r"/admin/official/inbox/(\d+)/status", path)
    if req.method == "POST" and official_status_match:
        from admin_official_web import official_thread_status

        return official_thread_status(req, int(official_status_match.group(1)))
    if req.method == "GET" and path == "/admin/official/scheduled":
        return official_home(req, "scheduled")
    if req.method == "GET" and path == "/admin/official/sent":
        return official_home(req, "sent")
    if req.method == "GET" and path == "/admin/official/templates":
        return official_home(req, "templates")
    if req.method == "GET" and path == "/admin/official/reports":
        return official_home(req, "reports")
    if req.method == "POST" and path == "/admin/official/send":
        return official_send(req)
    official_thread_match = re.fullmatch(r"/admin/official/inbox/(\d+)", path)
    if official_thread_match:
        dealer_id = int(official_thread_match.group(1))
        if req.method == "GET":
            return official_thread_page(req, dealer_id)
        if req.method == "POST":
            return official_thread_reply(req, dealer_id)
    official_cancel_match = re.fullmatch(r"/admin/official/campaigns/([^/]+)/cancel", path)
    if req.method == "POST" and official_cancel_match:
        return official_cancel(req, official_cancel_match.group(1))
    official_template_match = re.fullmatch(r"/admin/official/templates/([^/]+)", path)
    if req.method == "POST" and official_template_match:
        return official_template_save(req, official_template_match.group(1))
    if req.method == "POST" and path == "/admin/official/test-accounts":
        return official_test_accounts(req)
    if req.method == "GET" and path == "/vendor/register":
        return vendor_register_page()
    if req.method == "GET" and path == "/vendor/complete-profile":
        return vendor_complete_profile_page(req)
    if req.method == "POST" and path in {
        "/vendor/complete-profile",
        "/api/vendor/complete-profile",
    }:
        # App sends JSON + vendor_id; website form posts multipart/form-data with cookie.
        if (req.content_type or "").startswith("application/json"):
            body = req.get_json(silent=True) or {}
            vendor_id = int(body.get("vendor_id") or 0)
            return _json(complete_google_profile(vendor_id, body))
        return vendor_complete_profile_store(req)
    if req.method == "GET" and path == "/vendor/phone-auth":
        return vendor_phone_auth_page(req.args.get("mobile") or "")
    if req.method == "POST" and path == "/vendor/registerStore":
        return vendor_register_store(req)
    if req.method == "POST" and path == "/vendor/email-otp":
        return vendor_register_send_otp(req)
    if req.method == "POST" and path == "/vendor/email-verify":
        return vendor_register_verify_otp(req)
    if req.method == "POST" and path == "/vendor/mobile-otp":
        return vendor_register_send_mobile_otp(req)
    if req.method == "POST" and path == "/vendor/mobile-verify":
        return vendor_register_verify_mobile_otp(req)
    if req.method == "GET" and path == "/vendor/forgot-password":
        return vendor_forgot_page(req.args.get("email") or "")
    if req.method == "POST" and path == "/vendor/forgot-password":
        return vendor_forgot_send(req)
    if req.method == "POST" and path == "/vendor/reset-password":
        return vendor_reset_store(req)
    if req.method == "GET" and path == "/vendor/login":
        success = "Password updated. You can log in now." if req.args.get("reset") == "1" else ""
        return vendor_login_page(success=success)
    if req.method == "GET" and path == "/vendor/google-auth":
        return vendor_google_auth_page()
    if req.method == "POST" and path == "/vendor/loginAuth":
        return vendor_login_auth(req)
    if req.method == "POST" and path in {"/vendor/firebase-login", "/api/vendor/firebase-login"}:
        return _firebase_sign_in(req)
    if req.method == "POST" and path in {"/vendor/firebase-code", "/api/vendor/firebase-code"}:
        body = req.get_json(silent=True) or {}
        return _json(consume_app_handoff(body.get("code")))
    if req.method == "GET" and path == "/vendor/dashboard":
        return vendor_dashboard(req)
    if req.method == "GET" and path == "/vendor/profile":
        return vendor_profile_page(req)
    if req.method == "POST" and path == "/vendor/profile":
        return vendor_profile_store(req)
    if req.method == "GET" and path == "/vendor/seller-verification":
        return vendor_verification_page(req)
    if req.method == "POST" and path == "/vendor/seller-verification":
        return vendor_verification_store(req)
    if req.method == "GET" and path == "/vendor/search_products":
        return vendor_search_page(req)
    lot_view = re.fullmatch(r"/vendor/lot/(\d+)", path)
    if req.method == "GET" and lot_view:
        return vendor_lot_page(req, int(lot_view.group(1)))
    if req.method == "GET" and path == "/vendor/requirements":
        return vendor_requirements(req)
    if req.method == "GET" and path == "/vendor/requirements/create":
        return vendor_requirement_create(req)
    if req.method == "POST" and path == "/vendor/requirements":
        return vendor_requirement_store(req)
    requirement_close_page = re.fullmatch(r"/vendor/requirements/(\d+)/close", path)
    if req.method == "POST" and requirement_close_page:
        return vendor_requirement_close(req, int(requirement_close_page.group(1)))
    requirement_delete_page = re.fullmatch(r"/vendor/requirements/(\d+)/delete", path)
    if req.method == "POST" and requirement_delete_page:
        return vendor_requirement_delete(req, int(requirement_delete_page.group(1)))
    if req.method == "GET" and path == "/vendor/invoices":
        return vendor_invoice_list(req)
    invoice_view = re.fullmatch(r"/vendor/invoice/(\d+)", path)
    if req.method == "GET" and invoice_view:
        return vendor_invoice_page(req, int(invoice_view.group(1)))
    if req.method == "GET" and path == "/vendor/messages":
        return vendor_messages(req)
    message_poll = re.fullmatch(r"/vendor/messages/poll/(\d+)", path)
    if req.method == "GET" and message_poll:
        return vendor_message_poll(req, int(message_poll.group(1)))
    if req.method == "POST" and path == "/vendor/messages/send":
        return vendor_message_send(req)
    if req.method == "GET" and path == "/vendor/product_list":
        return vendor_product_list(req)
    stock_page = re.fullmatch(r"/vendor/stock-sheet/(\d+)", path)
    if req.method == "GET" and stock_page:
        return vendor_stock_sheet(req, int(stock_page.group(1)))
    if req.method == "GET" and path == "/vendor/add_product":
        return vendor_product_add(req)
    if req.method == "POST" and path == "/vendor/product_store":
        return vendor_product_store(req)
    product_edit = re.fullmatch(r"/vendor/product_edit/(\d+)", path)
    if req.method == "GET" and product_edit:
        return vendor_product_edit(req, int(product_edit.group(1)))
    product_save = re.fullmatch(r"/vendor/product_update/(\d+)", path)
    if req.method == "POST" and product_save:
        return vendor_product_save(req, int(product_save.group(1)))
    image_gone = re.fullmatch(r"/vendor/product_image_delete/(\d+)/([A-Za-z0-9._-]+)", path)
    if req.method == "GET" and image_gone:
        return vendor_product_delete_image(req, int(image_gone.group(1)), image_gone.group(2))
    product_on = re.fullmatch(r"/vendor/product_activate/(\d+)", path)
    if req.method == "GET" and product_on:
        return vendor_product_activate(req, int(product_on.group(1)))
    product_off = re.fullmatch(r"/vendor/product_deactivate/(\d+)", path)
    if req.method == "GET" and product_off:
        return vendor_product_deactivate(req, int(product_off.group(1)))
    product_gone = re.fullmatch(r"/vendor/product_delete/(\d+)", path)
    if req.method == "GET" and product_gone:
        return vendor_product_remove(req, int(product_gone.group(1)))
    if req.method == "POST" and path == "/vendor/warning/ack":
        return vendor_acknowledge(req)
    if req.method == "GET" and path == "/vendor/logout":
        return vendor_logout(req)

    if req.method == "GET" and path in {"/api/web/products", "/api/view_products"}:
        category = (req.args.get("category") or "").strip()
        vendor_id = (req.args.get("vendor_id") or "").strip()
        search = (req.args.get("search") or "").strip()
        for_web = path == "/api/web/products"
        session = vendor_session(req) if for_web else None
        products, vendor_cards = list_products(
            category,
            vendor_id,
            search,
            include_vendor=session is not None if for_web else True,
            for_web=for_web,
        )
        if path == "/api/web/products":
            return _json(
                {
                    "status": True,
                    "message": "Product list fetched successfully",
                    "authenticated": session is not None,
                    "vendor": auth_status(req)["vendor"],
                    "vendors": vendor_cards,
                    "data": products,
                }
            )
        return _json(
            {
                "status": True,
                "success": True,
                "message": "Product list fetched successfully",
                "data": products,
            }
        )

    if req.method == "GET" and path == "/api/searchProducts":
        search = (req.args.get("search") or "").strip()
        products, _vendors = list_products(search=search, include_vendor=True, only_active=False)
        return _json(
            {
                "status": True,
                "success": True,
                "message": "Product list fetched successfully",
                "data": products,
            }
        )

    vendor_match = re.fullmatch(r"/api/vendor_products/(\d+)", path)
    if req.method == "GET" and vendor_match:
        products, _vendors = list_products(vendor_id=vendor_match.group(1), include_vendor=True, only_active=False)
        return _json(
            {
                "status": True,
                "success": True,
                "message": "Vendor products fetched successfully",
                "data": products,
            }
        )

    if req.method == "GET" and path == "/api/categories":
        return _json(product_categories())

    if req.method == "GET" and path == "/api/market-listings":
        return _json(list_market(req.args.get("category") or "", req.args.get("search") or ""))

    market_one = re.fullmatch(r"/api/market-listings/(\d+)", path)
    if req.method == "GET" and market_one:
        payload, status = market_listing(int(market_one.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/public/product_list":
        return _json(public_product_list(req.args.get("category") or "", req.args.get("search") or ""))

    if req.method == "GET" and path == "/api/web/home-showcase":
        return _json(home_showcase())

    if req.method == "GET" and path == "/api/web/auth-status":
        return _json(auth_status(req))

    if req.method == "GET" and path == "/api/announcement":
        return _json({"success": True, "data": {"text": announcement_text()}})

    if req.method == "GET" and path == "/api/requirements/mine":
        payload, status = my_requirements(int(req.args.get("vendor_id") or 0))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/requirements":
        vendor_raw = (req.args.get("vendor_id") or "").strip()
        return _json(requirement_feed(int(vendor_raw) if vendor_raw.isdigit() else 0))

    if req.method == "POST" and path == "/api/requirements":
        payload, status = create_requirement(req)
        return _json(payload, status)

    requirement_close_public = re.fullmatch(r"/api/requirements/(\d+)/close", path)
    if req.method == "POST" and requirement_close_public:
        payload, status = close_requirement(req, int(requirement_close_public.group(1)))
        return _json(payload, status)

    requirement_delete_public = re.fullmatch(r"/api/requirements/(\d+)/delete", path)
    if req.method == "POST" and requirement_delete_public:
        payload, status = delete_requirement(req, int(requirement_delete_public.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/retail/products":
        return _json(retail_products(req.args.get("search") or "", req.args.get("category") or ""))

    retail_one = re.fullmatch(r"/api/retail/products/(\d+)", path)
    if req.method == "GET" and retail_one:
        payload, status = retail_product(int(retail_one.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/retail/categories":
        return _json(retail_categories())

    if req.method == "POST" and path == "/api/retail/inquiry":
        payload, status = retail_inquiry(req)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/contact-inquiry":
        payload, status = create_inquiry(req)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/forgot_password":
        body = req.get_json(silent=True) or {}
        payload, status = forgot_password(body)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/reset_password":
        body = req.get_json(silent=True) or {}
        payload, status = reset_password(body)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/login":
        body = req.get_json(silent=True) or {}
        return _json(login(body.get("username"), body.get("password")))

    if req.method == "POST" and path == "/api/vendor/email_otp":
        body = req.get_json(silent=True) or {}
        payload, status = send_email_otp(body)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/email_verify":
        body = req.get_json(silent=True) or {}
        payload, status = confirm_email_otp(body)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/mobile_verify":
        body = req.get_json(silent=True) or {}
        payload, status = confirm_mobile_otp(body)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/register":
        return _json(register(req.get_json(silent=True) or {}))

    if req.method in {"GET", "POST"} and path in {
        "/vendor/username-available",
        "/api/vendor/username-available",
    }:
        body = req.get_json(silent=True) or {}
        username = req.args.get("u") or req.args.get("username") or body.get("username") or ""
        shop = req.args.get("shop") or body.get("shop") or body.get("shop_name") or ""
        return _json(username_available(username, shop))

    if req.method in {"GET", "POST"} and path in {"/vendor/gst-check", "/api/vendor/gst-check"}:
        body = req.get_json(silent=True) or {}
        gstin = req.args.get("gstin") or body.get("gstin") or ""
        shop = req.args.get("shop_name") or body.get("shop_name") or body.get("shop") or ""
        state = req.args.get("state") or body.get("state") or ""
        contact = req.args.get("contact_person") or body.get("contact_person") or ""
        vendor_raw = req.args.get("vendor_id") or body.get("vendor_id") or 0
        try:
            vendor_id = int(vendor_raw or 0)
        except (TypeError, ValueError):
            vendor_id = 0
        return _json(check_gstin(gstin, shop, state, contact, vendor_id=vendor_id))

    if req.method == "POST" and path == "/api/vendor/profile":
        return _json(profile_update(req))

    if req.method == "POST" and path == "/api/vendor/shop_trust":
        return _json(shop_trust(req))

    if req.method == "POST" and path == "/api/vendor/delete_account":
        body, status = delete_account(req.get_json(silent=True) or {})
        return _json(body, status)

    if req.method == "POST" and path == "/api/vendor/push-token":
        payload, status = save_vendor_push(req)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/push-token/delete":
        payload, status = delete_vendor_push(req)
        return _json(payload, status)

    if path.startswith("/api/vendor/notifications") or path in {
        "/api/vendor/notification-prefs",
        "/api/vendor/language",
        "/api/vendor/chat-mute",
        "/api/vendor/chat-block",
        "/api/internal/notifications/tick",
    }:
        from notification_engine import (
            delete_vendor_tokens,
            dismiss,
            get_preferences,
            list_inbox,
            mark_read,
            save_language,
            save_preferences,
            set_block,
            set_mute,
            tick,
        )

        body = req.get_json(silent=True) or {}
        vendor_raw = body.get("vendor_id") or req.args.get("vendor_id") or 0
        try:
            vendor_id = int(vendor_raw)
        except (TypeError, ValueError):
            vendor_id = 0
        if path == "/api/internal/notifications/tick":
            payload, status = tick(req)
            return _json(payload, status)
        if vendor_id <= 0:
            return _json({"success": False, "message": "Vendor login required."}, 401)
        if req.method == "GET" and path == "/api/vendor/notifications":
            payload, status = list_inbox(
                vendor_id,
                req.args.get("kind") or "",
                req.args.get("cursor") or "",
                int(req.args.get("limit") or 20),
            )
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/notifications/read":
            payload, status = mark_read(vendor_id, str(body.get("id") or ""), bool(body.get("all")))
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/notifications/dismiss":
            payload, status = dismiss(vendor_id, str(body.get("id") or ""))
            return _json(payload, status)
        if req.method == "GET" and path == "/api/vendor/notification-prefs":
            payload, status = get_preferences(vendor_id)
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/notification-prefs":
            payload, status = save_preferences(vendor_id, body)
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/language":
            payload, status = save_language(vendor_id, str(body.get("language") or "en"))
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/chat-mute":
            payload, status = set_mute(vendor_id, int(body.get("contact_id") or 0), bool(body.get("muted", True)))
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/chat-block":
            payload, status = set_block(vendor_id, int(body.get("contact_id") or 0), bool(body.get("blocked", True)))
            return _json(payload, status)
        if req.method == "POST" and path == "/api/vendor/notifications/logout":
            delete_vendor_tokens(vendor_id)
            return _json({"success": True})

    if req.method == "POST" and path == "/api/vendor/warning/ack":
        body = req.get_json(silent=True) or {}
        raw_vendor = body.get("vendor_id") or 0
        try:
            vendor_id = int(raw_vendor)
        except (TypeError, ValueError):
            vendor_id = 0
        payload, status = acknowledge_warning(vendor_id)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/login":
        body = req.get_json(silent=True) or {}
        payload, status = admin_login(body.get("username"), body.get("password"))
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/refresh":
        from admin_api import refresh_session

        body = req.get_json(silent=True) or {}
        payload, status = refresh_session(str(body.get("refresh_token") or ""))
        return _json(payload, status)

    if req.method == "POST" and path == "/api/vendor/admin-access":
        from admin_access import vendor_admin_access

        body = req.get_json(silent=True) or {}
        payload, status = vendor_admin_access(body.get("vendor_id"), body.get("username") or "")
        return _json(payload, status)

    if req.method == "POST" and path == "/api/internal/daily-summary":
        if not _scheduler_ok(req):
            return _json({"success": False, "message": "Scheduler authentication required."}, 401)
        from admin_notify import maybe_run_daily_summary

        return _json(maybe_run_daily_summary())

    if req.method == "POST" and path == "/api/internal/listing-notifications":
        if not _scheduler_ok(req):
            return _json({"success": False, "message": "Scheduler authentication required."}, 401)
        from products_write import process_listing_notification_jobs

        return _json(process_listing_notification_jobs())

    if req.method == "POST" and path == "/api/internal/campaign-delivery":
        if not _scheduler_ok(req):
            return _json({"success": False, "message": "Scheduler authentication required."}, 401)
        from official_messages import process_campaign_jobs

        body = req.get_json(silent=True) or {}
        return _json(process_campaign_jobs(str(body.get("campaign_id") or "")))

    if req.method == "POST" and path == "/api/internal/gst-verify":
        if not _scheduler_ok(req):
            return _json({"success": False, "message": "Scheduler authentication required."}, 401)
        from gst_verify import run_batch_from_firestore

        body = req.get_json(silent=True) or {}
        return _json(
            run_batch_from_firestore(
                retries_only=bool(body.get("retries_only", True)),
                limit=int(body.get("limit") or 40),
            )
        )

    if req.method == "POST" and path == "/api/internal/engagement-reminders":
        if not _scheduler_ok(req):
            return _json({"success": False, "message": "Scheduler authentication required."}, 401)
        from notification_engine import run_engagement_reminders

        body = req.get_json(silent=True) or {}
        return _json(run_engagement_reminders(force=bool(body.get("force"))))

    if path in {"/api/admin/search", "/api/admin/official/poll", "/api/admin/dealers/suggest", "/api/admin/dealers/places"}:
        from admin_web import admin_session

        if admin_session(req) is not None or current_admin(req) is not None:
            if path.endswith("/search"):
                from admin_mobile import search_payload

                return _json(search_payload(req.args.get("q") or ""))
            if path.endswith("/dealers/suggest"):
                from admin_data import dealer_suggest

                return _json(dealer_suggest(req.args.get("q") or "", limit=int(req.args.get("limit") or 600)))
            if path.endswith("/dealers/places"):
                from admin_data import dealer_places

                return _json(dealer_places())
            from admin_official_web import official_poll

            return official_poll(req)
    if path.startswith("/api/admin/") and current_admin(req) is None:
        return _json({"success": False, "message": "Admin login required."}, 401)

    admin_session_row = current_admin(req) if path.startswith("/api/admin/") else None

    if req.method == "GET" and path == "/api/admin/analytics":
        from admin_mobile import analytics_payload

        return _json(
            analytics_payload(
                req.args.get("range") or req.args.get("preset") or "last_30",
                req.args.get("start") or "",
                req.args.get("end") or "",
            )
        )

    if req.method == "GET" and path == "/api/admin/dealers":
        from admin_mobile import dealers_payload

        return _json(dealers_payload(req.args.to_dict()))

    if req.method == "GET" and path == "/api/admin/dealers/suggest":
        from admin_data import dealer_suggest

        return _json(dealer_suggest(req.args.get("q") or "", limit=int(req.args.get("limit") or 600)))

    if req.method == "GET" and path == "/api/admin/dealers/places":
        from admin_data import dealer_places

        return _json(dealer_places())

    dealer_profile_match = re.fullmatch(r"/api/admin/dealers/(\d+)", path)
    if req.method == "GET" and dealer_profile_match:
        from admin_mobile import dealer_profile

        payload, status = dealer_profile(int(dealer_profile_match.group(1)))
        return _json(payload, status)
    if req.method == "POST" and dealer_profile_match:
        from admin_dealer_manage import preview_update, update_profile

        body = req.get_json(silent=True) or {}
        if body.get("preview"):
            payload, status = preview_update(int(dealer_profile_match.group(1)), body)
        else:
            payload, status = update_profile(int(dealer_profile_match.group(1)), body, admin_session_row)
        return _json(payload, status)

    dealer_password_match = re.fullmatch(r"/api/admin/dealers/(\d+)/password", path)
    if req.method == "POST" and dealer_password_match:
        from admin_dealer_manage import set_password

        payload, status = set_password(int(dealer_password_match.group(1)), req.get_json(silent=True) or {}, admin_session_row)
        return _json(payload, status)

    dealer_reset_match = re.fullmatch(r"/api/admin/dealers/(\d+)/password-reset", path)
    if req.method == "POST" and dealer_reset_match:
        from admin_dealer_manage import send_password_reset

        payload, status = send_password_reset(int(dealer_reset_match.group(1)), admin_session_row)
        return _json(payload, status)

    dealer_gst_match = re.fullmatch(r"/api/admin/dealers/(\d+)/gst", path)
    if req.method == "POST" and dealer_gst_match:
        from admin_dealer_manage import gst_action

        body = req.get_json(silent=True) or {}
        payload, status = gst_action(int(dealer_gst_match.group(1)), str(body.get("action") or ""), body, admin_session_row)
        return _json(payload, status)

    dealer_account_match = re.fullmatch(r"/api/admin/dealers/(\d+)/account", path)
    if req.method == "POST" and dealer_account_match:
        from admin_dealer_manage import account_action

        body = req.get_json(silent=True) or {}
        payload, status = account_action(int(dealer_account_match.group(1)), str(body.get("action") or ""), body, admin_session_row)
        return _json(payload, status)

    dealer_approve = re.fullmatch(r"/api/admin/dealers/(\d+)/approve", path)
    if req.method == "POST" and dealer_approve:
        from admin_mobile import approve_dealer

        payload, status = approve_dealer(int(dealer_approve.group(1)), admin_session_row)
        return _json(payload, status)

    dealer_reject = re.fullmatch(r"/api/admin/dealers/(\d+)/reject", path)
    if req.method == "POST" and dealer_reject:
        from admin_mobile import reject_dealer

        body = req.get_json(silent=True) or {}
        payload, status = reject_dealer(int(dealer_reject.group(1)), body.get("reason") or "", admin_session_row)
        return _json(payload, status)

    dealer_info = re.fullmatch(r"/api/admin/dealers/(\d+)/request-info", path)
    if req.method == "POST" and dealer_info:
        from admin_mobile import request_information

        body = req.get_json(silent=True) or {}
        payload, status = request_information(int(dealer_info.group(1)), body.get("instructions") or "", admin_session_row)
        return _json(payload, status)

    dealer_note = re.fullmatch(r"/api/admin/dealers/(\d+)/notes", path)
    if req.method == "POST" and dealer_note:
        from admin_warnings import save_note

        body = req.get_json(silent=True) or {}
        payload, status = save_note(int(dealer_note.group(1)), body.get("note") or "", admin_session_row)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/gst":
        from admin_mobile import gst_queue

        return _json(gst_queue())

    if req.method == "POST" and path == "/api/admin/gst/batch":
        from gst_verify import run_batch_from_firestore

        body = req.get_json(silent=True) or {}
        return _json(
            run_batch_from_firestore(
                retries_only=bool(body.get("retries_only")),
                limit=int(body.get("limit") or 40),
            )
        )

    if req.method == "GET" and path == "/api/admin/audit":
        from admin_mobile import audit_payload

        return _json(audit_payload())

    if req.method == "GET" and path == "/api/admin/warnings":
        from admin_mobile import warnings_payload

        return _json(warnings_payload())

    if req.method == "POST" and path == "/api/admin/warnings":
        from admin_warnings import send_warning

        payload, status = send_warning(req.get_json(silent=True) or {}, admin_session_row)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/access":
        from admin_access import list_access

        return _json(list_access())

    if req.method == "POST" and path == "/api/admin/access":
        from admin_access import save_access

        payload, status = save_access(req.get_json(silent=True) or {}, admin_session_row)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/notification-prefs":
        from admin_notify import load_prefs

        admin_id = int((admin_session_row or {}).get("admin_id") or 0)
        return _json({"success": True, "prefs": load_prefs(admin_id)})

    if req.method == "POST" and path == "/api/admin/notification-prefs":
        from admin_notify import save_prefs

        admin_id = int((admin_session_row or {}).get("admin_id") or 0)
        payload, status = save_prefs(admin_id, req.get_json(silent=True) or {})
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/daily-summary":
        from admin_notify import load_summary_config

        return _json({"success": True, "config": load_summary_config()})

    if req.method == "POST" and path == "/api/admin/daily-summary":
        from admin_notify import save_summary_config

        payload, status = save_summary_config(req.get_json(silent=True) or {}, admin_session_row)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/engagement":
        from notification_engine import engagement_settings

        return _json({"success": True, "config": engagement_settings()})

    if req.method == "POST" and path == "/api/admin/engagement":
        from notification_engine import save_engagement_settings

        payload, status = save_engagement_settings(req.get_json(silent=True) or {}, admin_session_row)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/logout":
        from admin_api import logout_session

        return _json(logout_session(req))

    if req.method == "GET" and path == "/api/admin/dashboard":
        return _json(dashboard())

    if req.method == "GET" and path == "/api/admin/vendors":
        return _json(vendors(req.args.get("filter") or "all"))

    if req.method == "POST" and path == "/api/admin/vendors":
        payload, status = vendor_store(req)
        return _json(payload, status)

    admin_vendor = re.fullmatch(r"/api/admin/vendors/(\d+)", path)
    if req.method == "GET" and admin_vendor:
        payload, status = vendor_show(int(admin_vendor.group(1)))
        return _json(payload, status)

    if req.method == "POST" and admin_vendor:
        payload, status = vendor_update(req, int(admin_vendor.group(1)))
        return _json(payload, status)

    admin_activate = re.fullmatch(r"/api/admin/vendors/(\d+)/activate", path)
    if req.method == "POST" and admin_activate:
        payload, status = activate(int(admin_activate.group(1)))
        return _json(payload, status)

    admin_deactivate = re.fullmatch(r"/api/admin/vendors/(\d+)/deactivate", path)
    if req.method == "POST" and admin_deactivate:
        payload, status = deactivate(int(admin_deactivate.group(1)))
        return _json(payload, status)

    admin_delete = re.fullmatch(r"/api/admin/vendors/(\d+)/delete", path)
    if req.method == "POST" and admin_delete:
        payload, status = delete_vendor(int(admin_delete.group(1)))
        return _json(payload, status)

    admin_warn = re.fullmatch(r"/api/admin/vendors/(\d+)/warn", path)
    if req.method == "POST" and admin_warn:
        payload, status = warn_vendor(req, int(admin_warn.group(1)))
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/announcement":
        payload, status = save_announcement(req)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/app-update":
        payload, status = app_update_admin_get()
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/app-update":
        payload, status = app_update_admin_save(req)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/app-update/notify":
        payload, status = app_update_admin_notify(req)
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/gst-alert":
        payload, status = gst_alert()
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/push-test":
        payload, status = push_test()
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/push-token":
        payload, status = save_admin_push(req, current_admin(req) or {})
        return _json(payload, status)

    if req.method == "POST" and path == "/api/admin/push-token/delete":
        payload, status = delete_admin_push(req)
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/inquiries":
        return _json(inquiries())

    if req.method == "GET" and path == "/api/admin/chats":
        return _json({"success": True, "data": admin_threads()})

    admin_chat_json = re.fullmatch(r"/api/admin/chats/(\d+)/(\d+)", path)
    if req.method == "GET" and admin_chat_json:
        left = int(admin_chat_json.group(1))
        right = int(admin_chat_json.group(2))
        return _json({"success": True, "data": admin_thread(left, right)})

    inquiry_match = re.fullmatch(r"/api/admin/inquiries/(\d+)", path)
    if req.method == "GET" and inquiry_match:
        payload, status = inquiry_show(int(inquiry_match.group(1)))
        return _json(payload, status)

    inquiry_delete_match = re.fullmatch(r"/api/admin/inquiries/(\d+)/delete", path)
    if req.method == "POST" and inquiry_delete_match:
        payload, status = inquiry_delete(int(inquiry_delete_match.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/invoices":
        return _json(invoices())

    invoice_page = re.fullmatch(r"/api/admin/invoices/(\d+)/html", path)
    if req.method == "GET" and invoice_page:
        return invoice_html(int(invoice_page.group(1)))

    invoice_match = re.fullmatch(r"/api/admin/invoices/(\d+)", path)
    if req.method == "GET" and invoice_match:
        payload, status = invoice_show(int(invoice_match.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/products":
        from admin_content_web import filter_admin_listings

        payload = admin_products()
        payload["data"] = filter_admin_listings(payload.get("data") or [], req.args.get("filter") or "all")
        return _json(payload)

    product_detail_match = re.fullmatch(r"/api/admin/products/(\d+)", path)
    if req.method == "GET" and product_detail_match:
        payload, status = product_detail(int(product_detail_match.group(1)))
        return _json(payload, status)
    if req.method == "POST" and product_detail_match:
        body = req.get_json(silent=True) or {}
        payload, status = admin_update_product(req, int(product_detail_match.group(1)), current_admin(req), notify=bool(body.get("notify")))
        return _json(payload, status)

    product_delete = re.fullmatch(r"/api/admin/products/(\d+)/delete", path)
    if req.method == "POST" and product_delete:
        body = req.get_json(silent=True) or {}
        payload, status = admin_delete_product(
            int(product_delete.group(1)),
            current_admin(req),
            reason=str(body.get("reason") or ""),
            notify=bool(body.get("notify")),
        )
        return _json(payload, status)

    product_hide = re.fullmatch(r"/api/admin/products/(\d+)/hide", path)
    if req.method == "POST" and product_hide:
        body = req.get_json(silent=True) or {}
        payload, status = hide_product(int(product_hide.group(1)), current_admin(req), notify=bool(body.get("notify")), reason=str(body.get("reason") or ""))
        return _json(payload, status)

    product_restore = re.fullmatch(r"/api/admin/products/(\d+)/restore", path)
    if req.method == "POST" and product_restore:
        body = req.get_json(silent=True) or {}
        payload, status = restore_product(int(product_restore.group(1)), current_admin(req), notify=bool(body.get("notify")))
        return _json(payload, status)

    product_permanent = re.fullmatch(r"/api/admin/products/(\d+)/permanent-delete", path)
    if req.method == "POST" and product_permanent:
        body = req.get_json(silent=True) or {}
        payload, status = permanent_delete_product(int(product_permanent.group(1)), current_admin(req), confirm=str(body.get("confirm") or ""))
        return _json(payload, status)

    product_date = re.fullmatch(r"/api/admin/products/(\d+)/stock-date", path)
    if req.method == "POST" and product_date:
        payload, status = admin_set_stock_date(int(product_date.group(1)), req.get_json(silent=True) or {})
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/requirements":
        return _json(requirements(req.args.get("filter") or "all"))

    requirement_match = re.fullmatch(r"/api/admin/requirements/(\d+)", path)
    if req.method == "GET" and requirement_match:
        payload, status = requirement_show(int(requirement_match.group(1)))
        return _json(payload, status)

    requirement_close_match = re.fullmatch(r"/api/admin/requirements/(\d+)/close", path)
    if req.method == "POST" and requirement_close_match:
        payload, status = requirement_close(int(requirement_close_match.group(1)))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/requirements/list":
        return _json(admin_requirements_list(req.args.get("filter") or "all"))

    requirement_hide = re.fullmatch(r"/api/admin/requirements/(\d+)/hide", path)
    if req.method == "POST" and requirement_hide:
        body = req.get_json(silent=True) or {}
        payload, status = hide_requirement(int(requirement_hide.group(1)), current_admin(req), notify=bool(body.get("notify")), reason=str(body.get("reason") or ""))
        return _json(payload, status)

    requirement_restore = re.fullmatch(r"/api/admin/requirements/(\d+)/restore", path)
    if req.method == "POST" and requirement_restore:
        body = req.get_json(silent=True) or {}
        payload, status = restore_requirement(int(requirement_restore.group(1)), current_admin(req), notify=bool(body.get("notify")))
        return _json(payload, status)

    requirement_delete = re.fullmatch(r"/api/admin/requirements/(\d+)/delete", path)
    if req.method == "POST" and requirement_delete:
        body = req.get_json(silent=True) or {}
        payload, status = soft_delete_requirement(int(requirement_delete.group(1)), current_admin(req), reason=str(body.get("reason") or ""), notify=bool(body.get("notify")))
        return _json(payload, status)

    requirement_permanent = re.fullmatch(r"/api/admin/requirements/(\d+)/permanent-delete", path)
    if req.method == "POST" and requirement_permanent:
        body = req.get_json(silent=True) or {}
        payload, status = permanent_delete_requirement(int(requirement_permanent.group(1)), current_admin(req), confirm=str(body.get("confirm") or ""))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/shorts":
        return _json(admin_shorts())

    short_hide = re.fullmatch(r"/api/admin/shorts/([^/]+)/hide", path)
    if req.method == "POST" and short_hide:
        body = req.get_json(silent=True) or {}
        payload, status = hide_short(short_hide.group(1), current_admin(req), notify=bool(body.get("notify")), reason=str(body.get("reason") or ""))
        return _json(payload, status)

    short_restore = re.fullmatch(r"/api/admin/shorts/([^/]+)/restore", path)
    if req.method == "POST" and short_restore:
        body = req.get_json(silent=True) or {}
        payload, status = restore_short(short_restore.group(1), current_admin(req), notify=bool(body.get("notify")))
        return _json(payload, status)

    short_delete_admin = re.fullmatch(r"/api/admin/shorts/([^/]+)/delete", path)
    if req.method == "POST" and short_delete_admin:
        body = req.get_json(silent=True) or {}
        payload, status = soft_delete_short(short_delete_admin.group(1), current_admin(req), reason=str(body.get("reason") or ""), notify=bool(body.get("notify")))
        return _json(payload, status)

    short_permanent = re.fullmatch(r"/api/admin/shorts/([^/]+)/permanent-delete", path)
    if req.method == "POST" and short_permanent:
        body = req.get_json(silent=True) or {}
        payload, status = permanent_delete_short(short_permanent.group(1), current_admin(req), confirm=str(body.get("confirm") or ""))
        return _json(payload, status)

    if path.startswith("/api/admin/official"):
        ensure_official_account()
    if req.method == "GET" and path == "/api/admin/official/dealers":
        return _json(search_dealers(req.args.get("q") or ""))
    if req.method == "POST" and path == "/api/admin/official/preview":
        return _json(preview_recipients(req.get_json(silent=True) or {}))
    if req.method == "POST" and path == "/api/admin/official/send":
        payload, status = official_compose(req, current_admin(req))
        return _json(payload, status)
    if req.method == "GET" and path == "/api/admin/official/inbox":
        return _json(official_inbox())
    official_thread_json = re.fullmatch(r"/api/admin/official/inbox/(\d+)", path)
    if req.method == "GET" and official_thread_json:
        return _json(official_thread(int(official_thread_json.group(1))))
    if req.method == "POST" and official_thread_json:
        body = req.get_json(silent=True) or {}
        payload, status = official_reply(
            int(official_thread_json.group(1)),
            str(body.get("message") or ""),
            current_admin(req),
            client_message_id=str(body.get("client_message_id") or ""),
        )
        return _json(payload, status)
    if req.method == "GET" and path == "/api/admin/official/campaigns":
        return _json(list_campaigns(req.args.get("status") or ""))
    official_cancel_json = re.fullmatch(r"/api/admin/official/campaigns/([^/]+)/cancel", path)
    if req.method == "POST" and official_cancel_json:
        payload, status = cancel_campaign(official_cancel_json.group(1), current_admin(req))
        return _json(payload, status)
    if req.method == "GET" and path == "/api/admin/official/templates":
        return _json(official_templates())
    official_template_json = re.fullmatch(r"/api/admin/official/templates/([^/]+)", path)
    if req.method == "POST" and official_template_json:
        payload, status = save_template(official_template_json.group(1), req.get_json(silent=True) or {})
        return _json(payload, status)
    if req.method == "GET" and path == "/api/admin/campaigns/catalog":
        from admin_campaigns import catalog

        return _json(catalog())
    if req.method == "POST" and path == "/api/admin/campaigns/preview":
        from admin_campaigns import preview

        return _json(preview(req.get_json(silent=True) or {}))
    if req.method == "POST" and path == "/api/admin/campaigns/save":
        from admin_campaigns import save as save_campaign

        payload, status = save_campaign(req, current_admin(req))
        return _json(payload, status)
    if req.method == "GET" and path == "/api/admin/campaigns":
        from admin_campaigns import campaigns as list_admin_campaigns

        return _json(list_admin_campaigns(req.args.get("status") or ""))
    if req.method == "GET" and path == "/api/admin/campaigns/analytics":
        from admin_campaigns import analytics as campaign_analytics

        return _json(campaign_analytics(req.args.get("range") or "last_30", req.args.get("start") or "", req.args.get("end") or ""))
    campaign_cancel_json = re.fullmatch(r"/api/admin/campaigns/([^/]+)/cancel", path)
    if req.method == "POST" and campaign_cancel_json:
        from admin_campaigns import cancel as cancel_admin_campaign

        payload, status = cancel_admin_campaign(campaign_cancel_json.group(1), current_admin(req))
        return _json(payload, status)
    campaign_dup_json = re.fullmatch(r"/api/admin/campaigns/([^/]+)/duplicate", path)
    if req.method == "POST" and campaign_dup_json:
        from admin_campaigns import duplicate as duplicate_campaign

        payload, status = duplicate_campaign(campaign_dup_json.group(1), current_admin(req))
        return _json(payload, status)

    if req.method == "GET" and path == "/api/admin/official/reports":
        return _json(official_reports({
            "status": req.args.get("status") or "",
            "audience": req.args.get("audience") or "",
            "date": req.args.get("date") or "",
            "recipient": req.args.get("recipient") or "",
        }))

    status_match = re.fullmatch(r"/api/vendor/status/(\d+)", path)
    if req.method == "GET" and status_match:
        body, status = vendor_status(status_match.group(1))
        return _json(body, status)

    if req.method == "GET" and path == "/api/support/official":
        from official_account import official_public_fields, official_vendor, official_vendor_id

        vendor = official_vendor() or {}
        extra = official_public_fields(vendor)
        return _json(
            {
                "success": True,
                "id": official_vendor_id(),
                "shop_name": vendor.get("shop_name") or "My Laptop Market",
                "username": vendor.get("username") or "mylaptopmarket",
                "logo_url": extra.get("contact_logo_url"),
                "is_official": 1,
                "official_verified": 1,
                "account_label": "Official Account",
                "gst_verified": 0,
            }
        )

    conv_match = re.fullmatch(r"/api/messages/conversations/(\d+)", path)
    if req.method == "GET" and conv_match:
        return _json(conversations(int(conv_match.group(1))))

    chat_match = re.fullmatch(r"/api/messages/chat/(\d+)/(\d+)", path)
    if req.method == "GET" and chat_match:
        return _json(chat(int(chat_match.group(1)), int(chat_match.group(2))))

    if req.method == "POST" and path == "/api/messages/send":
        body = req.get_json(silent=True) or {}
        payload, status = send_message(body.get("sender_id"), body.get("receiver_id"), body.get("message"))
        return _json(payload, status)

    contact_match = re.fullmatch(r"/api/messages/contacts/(\d+)", path)
    if req.method == "GET" and contact_match:
        return _json(contacts(int(contact_match.group(1))))

    if req.method == "POST" and path == "/api/products/add":
        body, status = add_product(req)
        return _json(body, status)

    if req.method == "GET" and path == "/api/products/by-request":
        vendor_raw = (req.args.get("vendor_id") or "").strip()
        request_key = (req.args.get("client_request_id") or "").strip()
        if not vendor_raw.isdigit() or not request_key:
            return _json({"status": False, "message": "Listing not found"}, 404)
        from products_write import listing_by_request

        body, status = listing_by_request(int(vendor_raw), request_key)
        return _json(body, status)

    update_match = re.fullmatch(r"/api/products/update/(\d+)", path)
    if req.method == "POST" and update_match:
        body, status = update_product(req, int(update_match.group(1)))
        return _json(body, status)

    short_delete = re.fullmatch(r"/api/products/(\d+)/short/delete", path)
    if req.method == "POST" and short_delete:
        body, status = delete_short(req, int(short_delete.group(1)))
        return _json(body, status)

    short_match = re.fullmatch(r"/api/products/(\d+)/short", path)
    if req.method == "POST" and short_match:
        body, status = upload_short(req, int(short_match.group(1)))
        return _json(body, status)

    if req.method == "GET" and path == "/api/app-update":
        body, status = app_update_public()
        return _json(body, status)

    if req.method == "GET" and path == "/api/shorts":
        body, status = list_shorts(req)
        return _json(body, status)

    if req.method == "POST" and path == "/api/shorts":
        body, status = create_short(req)
        return _json(body, status)

    if req.method == "POST" and path == "/api/media/video-session":
        body, status = start_video_upload(req)
        return _json(body, status)

    if req.method == "POST" and path == "/api/media/product-image":
        body, status = upload_product_image(req)
        return _json(body, status)

    independent_short_delete = re.fullmatch(r"/api/shorts/(\d+)/delete", path)
    if req.method == "POST" and independent_short_delete:
        body, status = delete_independent_short(req, int(independent_short_delete.group(1)))
        return _json(body, status)

    delete_match = re.fullmatch(r"/api/products/delete/(\d+)", path)
    if req.method == "POST" and delete_match:
        body, status = delete_product(req, int(delete_match.group(1)))
        return _json(body, status)

    sheet_delete = re.fullmatch(r"/api/products/(\d+)/stock-sheet/delete", path)
    if req.method == "POST" and sheet_delete:
        body, status = delete_stock_sheet(req, int(sheet_delete.group(1)))
        return _json(body, status)

    sheet_match = re.fullmatch(r"/api/products/(\d+)/stock-sheet", path)
    if sheet_match:
        product_id = int(sheet_match.group(1))
        if req.method == "POST":
            body, status = upload_stock_sheet(req, product_id)
            return _json(body, status)
        if req.method == "GET":
            vendor_raw = (req.args.get("vendor_id") or "").strip()
            body, status = read_stock_sheet(product_id, int(vendor_raw) if vendor_raw.isdigit() else 0)
            return _json(body, status)

    media_match = re.fullmatch(r"/api/media/products/([A-Za-z0-9._-]+)", path)
    if req.method in {"GET", "HEAD"} and media_match:
        return read_product_image(media_match.group(1), req)

    vendor_media = re.fullmatch(r"/api/media/vendors/([A-Za-z0-9._-]+)", path)
    if req.method in {"GET", "HEAD"} and vendor_media:
        return read_stored_image("vendors", vendor_media.group(1), req)

    official_media = re.fullmatch(r"/api/media/official/([A-Za-z0-9._-]+)", path)
    if req.method in {"GET", "HEAD"} and official_media:
        return read_stored_image("official", official_media.group(1), req)

    return _json({"status": False, "message": "Not found"}, 404)
